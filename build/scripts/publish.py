#!/usr/bin/env python3
"""Publishes the Obsidia mod jars of Minecraft version checkouts to Modrinth or CurseForge.

Usage::

    build/scripts/publish.py --site {modrinth,curseforge} [--dry-run] [--ledger FILE] CHECKOUT...

Every checkout (``minecraft/1.21.1`` ...) is a built Minecraft version branch. A mod ``mods/<name>`` is published
only when its ``gradle.properties`` has ``publish_enabled=true`` and the id of the site (``modrinth_id`` or
``curseforge_id``; ``curseforge_slug`` names it in the relations of the mods that depend on it). The changelog of a
version is the section ``## <mod_version>`` of ``mods/<name>/CHANGELOG.md``. Dependencies come from ``depends``
(required) and ``suggests`` (optional) of the jar's ``fabric.mod.json``, from ``depends`` of a Quilt jar's
``quilt.mod.json`` (optional when marked so), or from ``dependencies`` of ``META-INF/neoforge.mods.toml`` (NeoForge) or
``META-INF/mods.toml`` (Forge), mapped to site projects by ``SLUGS``. The jar's environment (``*``, ``client``,
``server``) becomes the environment the site requires. A Forge jar is published for every loader of ``LOADERS``.

A jar is skipped when the site already has it (Modrinth: a version with its version number, loader and Minecraft
version; CurseForge: a file with its name, in which CurseForge stores every ``+`` as ``-``, or with its display name) or
when the ledger lists it. The ledger records every upload as soon as
it succeeds, because the CurseForge Core API does not list files still under moderation and the upload API cannot
list files at all; the release workflow keeps it between runs. Every jar is checked before the first upload, so an
error uploads nothing, and a run that failed halfway uploads only what is still missing when repeated. With
``--dry-run`` everything is checked and the metadata of every upload is printed, but nothing is uploaded.

Environment: ``MODRINTH_TOKEN`` (Modrinth personal access token with the scopes "Create versions", "Read versions"
and "Read projects"); ``CURSEFORGE_TOKEN`` (CurseForge upload token) and ``CURSEFORGE_API_KEY`` (CurseForge Core API
key, to list the files already uploaded). When the chosen site has no token, it is skipped with a warning.
"""

import argparse
import json
import os
import sys
import tomllib
import urllib.error
import urllib.parse
import urllib.request
import uuid
import zipfile
from dataclasses import dataclass, field
from pathlib import Path

SLUGS = {
    "fabric-api": "fabric-api",
    "azurelib": "azurelib",
    "modmenu": "modmenu",
    "jade": "jade",
    "emi": "emi",
    "jei": "jei",
}
"""Site project slugs of the third-party mods Obsidia mods may depend on, by mod id."""

IGNORED = {"minecraft", "fabricloader", "quilt_loader", "neoforge", "forge", "java"}
"""Mod ids of dependencies that are not site projects."""

LOADER_NAMES = {"fabric": "Fabric", "quilt": "Quilt", "neoforge": "NeoForge", "forge": "Forge"}
"""Display names of the supported loaders, by loader part name."""

LOADERS = {"fabric": ["fabric"], "quilt": ["quilt"], "neoforge": ["neoforge"], "forge": ["forge"]}
"""Loaders that run the jar of a loader part: NeoForge for Minecraft 1.20.1, where the Forge part exists, runs Forge mods."""

TOML_METADATA = {"neoforge": "META-INF/neoforge.mods.toml", "forge": "META-INF/mods.toml"}
"""Metadata files of the loaders that describe mods in TOML, by loader part name."""

CURSEFORGE_LOADER_TYPES = {"forge": 1, "fabric": 4, "quilt": 5, "neoforge": 6}
"""CurseForge Core API mod loader types, by loader part name."""

MODRINTH_ENVIRONMENTS = {"*": "client_and_server", "client": "client_only", "server": "server_only"}
"""Modrinth environments, by mod metadata environment."""

CURSEFORGE_ENVIRONMENTS = {"*": ["Client", "Server"], "client": ["Client"], "server": ["Server"]}
"""CurseForge environment game version names, by mod metadata environment."""

MODRINTH_API = "https://api.modrinth.com/v2"
"""Base URL of the Modrinth API."""

CURSEFORGE_UPLOAD_API = "https://minecraft.curseforge.com/api"
"""Base URL of the CurseForge upload API."""

CURSEFORGE_CORE_API = "https://api.curseforge.com/v1"
"""Base URL of the CurseForge Core API."""

USER_AGENT = f"{os.environ.get('GITHUB_REPOSITORY', 'obsidia')}/release"
"""User agent sent with every request."""


class PublishError(Exception):
    """A problem that stops the run before or during the uploads."""


def annotate(level, message):
    """Prints a GitHub Actions annotation.

    :param level: ``notice``, ``warning`` or ``error``
    :param message: the text of the annotation
    """
    print(f"::{level}::{message}", file=sys.stderr if level == "error" else sys.stdout, flush=True)


def request(method, url, headers=None, params=None, body=None, content_type=None, allow_404=False):
    """Sends an HTTP request and returns the decoded JSON answer.

    :param method: the HTTP method
    :param url: the URL without the query
    :param headers: extra headers
    :param params: query parameters
    :param body: the request body as bytes
    :param content_type: the content type of the body
    :param allow_404: whether a 404 answer returns ``None`` instead of failing
    :return: the decoded answer, or ``None`` for an allowed 404
    :raises PublishError: when the server answers with an error
    """
    if params:
        url = f"{url}?{urllib.parse.urlencode(params)}"
    all_headers = {"User-Agent": USER_AGENT, **(headers or {})}
    if content_type:
        all_headers["Content-Type"] = content_type
    try:
        with urllib.request.urlopen(urllib.request.Request(url, body, all_headers, method=method)) as response:
            return json.loads(response.read() or b"null")
    except urllib.error.HTTPError as error:
        if allow_404 and error.code == 404:
            return None
        raise PublishError(f"{method} {url} answered {error.code}: {error.read().decode(errors='replace')}") from None


def multipart(metadata_field, metadata, jar):
    """Encodes an upload as ``multipart/form-data``.

    :param metadata_field: the name of the JSON metadata field
    :param metadata: the metadata to send as JSON
    :param jar: the path of the jar to send as the field ``file``
    :return: the body and its content type
    """
    boundary = uuid.uuid4().hex
    parts = [
        (f'name="{metadata_field}"', "application/json", json.dumps(metadata).encode()),
        (f'name="file"; filename="{jar.name}"', "application/java-archive", jar.read_bytes()),
    ]
    body = b"".join(
        f"--{boundary}\r\nContent-Disposition: form-data; {disposition}\r\nContent-Type: {kind}\r\n\r\n".encode()
        + data + b"\r\n"
        for disposition, kind, data in parts
    )
    return body + f"--{boundary}--\r\n".encode(), f"multipart/form-data; boundary={boundary}"


def read_properties(path):
    """Reads a ``gradle.properties`` file.

    :param path: the file to read
    :return: the properties by key
    """
    properties = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        key, separator, value = line.partition("=")
        if separator and not key.lstrip().startswith("#"):
            properties[key.strip()] = value.strip()
    return properties


def read_changelog(path, version):
    """Reads the section ``## <version>`` of a changelog.

    :param path: the changelog file
    :param version: the version whose section is read
    :return: the section without its heading, stripped, or an empty string when there is none
    """
    if not path.is_file():
        return ""
    lines, inside = [], False
    for line in path.read_text(encoding="utf-8").splitlines():
        if line.startswith("## "):
            inside = line.split()[1:2] == [version]
        elif inside:
            lines.append(line)
    return "\n".join(lines).strip()


def read_toml_metadata(toml):
    """Turns the metadata of a NeoForge or Forge mod into the shape of ``fabric.mod.json``.

    :param toml: the decoded metadata, which describes one mod
    :return: ``version``, ``name``, ``environment``, ``depends`` and ``suggests`` of the mod
    """
    mod = toml["mods"][0]
    required = {entry["modId"]: entry["type"] == "required" if "type" in entry else entry["mandatory"]
                for entry in toml.get("dependencies", {}).get(mod["modId"], [])}
    return {
        "version": mod["version"],
        "name": mod["displayName"],
        "environment": "*",
        "depends": {dependency: "*" for dependency in required if required[dependency]},
        "suggests": {dependency: "*" for dependency in required if not required[dependency]},
    }


def read_metadata(jar, loader):
    """Reads the metadata of a mod jar in the shape of ``fabric.mod.json``.

    :param jar: the mod jar
    :param loader: the loader part name
    :return: ``version``, ``name``, ``environment``, ``depends`` and ``suggests`` of the mod
    """
    with zipfile.ZipFile(jar) as archive:
        if loader in TOML_METADATA:
            return read_toml_metadata(tomllib.loads(archive.read(TOML_METADATA[loader]).decode()))
        if loader != "quilt":
            return json.loads(archive.read("fabric.mod.json"))
        quilt = json.loads(archive.read("quilt.mod.json"))
    dependencies = [{"id": entry} if isinstance(entry, str) else entry
                    for entry in quilt["quilt_loader"].get("depends", [])]
    return {
        "version": quilt["quilt_loader"]["version"],
        "name": quilt["quilt_loader"]["metadata"]["name"],
        "environment": quilt.get("minecraft", {}).get("environment", "*"),
        "depends": {entry["id"]: "*" for entry in dependencies if not entry.get("optional")},
        "suggests": {entry["id"]: "*" for entry in dependencies if entry.get("optional")},
    }


class Ledger:
    """The record of every upload, one line ``<site> <project> <file name>`` each."""

    def __init__(self, path):
        """Opens a ledger, creating its file when it is missing.

        :param path: the ledger file, or ``None`` for a ledger that is neither read nor written
        """
        self.path = path
        self.entries = set()
        if path:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.touch()
            self.entries = set(path.read_text(encoding="utf-8").splitlines())

    def has(self, site, project, file_name):
        """Tells whether the ledger lists an upload.

        :param site: the site name
        :param project: the site project id
        :param file_name: the name of the uploaded jar
        :return: whether the upload is listed
        """
        return f"{site} {project} {file_name}" in self.entries

    def add(self, site, project, file_name):
        """Records an upload right away.

        :param site: the site name
        :param project: the site project id
        :param file_name: the name of the uploaded jar
        """
        entry = f"{site} {project} {file_name}"
        self.entries.add(entry)
        if self.path:
            with self.path.open("a", encoding="utf-8") as file:
                file.write(entry + "\n")


@dataclass
class Upload:
    """One mod jar to upload to the site."""

    jar: Path
    """The mod jar."""
    project: str
    """The site project id."""
    loader: str
    """The loader part name."""
    minecraft: str
    """The Minecraft version."""
    version: str
    """The version of the jar, ``<mod_version>+<minecraft>``."""
    name: str
    """The display name of the version."""
    changelog: str
    """The changelog of the version, in Markdown."""
    environment: str
    """The environment of the mod, ``*``, ``client`` or ``server``."""
    dependencies: list = field(default_factory=list)
    """The dependencies as ``(target, required)``: site project id (Modrinth) or slug (CurseForge)."""


class Site:
    """A site mods are published to."""

    name = ""
    """The site name used on the command line, in the ledger and in ``<name>_id``."""
    dependency_key = ""
    """The key of ``gradle.properties`` that names an Obsidia mod in the dependencies of others."""

    def has(self, upload):
        """Tells whether the site already has the jar of an upload.

        :param upload: the upload to look for
        :return: whether the site has it
        """
        raise NotImplementedError

    def resolve(self, slug):
        """Turns a project slug into the reference the site expects in the dependencies.

        :param slug: the project slug or id
        :return: the reference
        """
        return slug

    def payload(self, upload):
        """Builds the metadata of an upload.

        :param upload: the upload
        :return: the metadata sent with the jar
        """
        raise NotImplementedError

    def upload(self, upload, payload):
        """Uploads a jar.

        :param upload: the upload
        :param payload: its metadata from :meth:`payload`
        """
        raise NotImplementedError


class Modrinth(Site):
    """Modrinth, through its API v2."""

    name = "modrinth"
    dependency_key = "modrinth_id"

    def __init__(self, token):
        """Creates the site.

        :param token: the Modrinth personal access token
        """
        self.headers = {"Authorization": token}
        self.project_ids = {}

    def has(self, upload):
        versions = request("GET", f"{MODRINTH_API}/project/{upload.project}/version", self.headers, {
            "loaders": json.dumps(LOADERS[upload.loader]),
            "game_versions": json.dumps([upload.minecraft]),
        })
        return any(version["version_number"] == upload.version for version in versions)

    def resolve(self, slug):
        if slug not in self.project_ids:
            self.project_ids[slug] = request("GET", f"{MODRINTH_API}/project/{slug}", self.headers)["id"]
        return self.project_ids[slug]

    def payload(self, upload):
        return {
            "name": upload.name,
            "version_number": upload.version,
            "changelog": upload.changelog,
            "dependencies": [{"project_id": target, "dependency_type": "required" if required else "optional"}
                             for target, required in upload.dependencies],
            "game_versions": [upload.minecraft],
            "version_type": "release",
            "loaders": LOADERS[upload.loader],
            "featured": True,
            "project_id": upload.project,
            "file_parts": ["file"],
            "primary_file": "file",
            "environment": MODRINTH_ENVIRONMENTS[upload.environment],
        }

    def upload(self, upload, payload):
        body, content_type = multipart("data", payload, upload.jar)
        request("POST", f"{MODRINTH_API}/version", self.headers, body=body, content_type=content_type)


class CurseForge(Site):
    """CurseForge, through its upload API and, to list uploaded files, its Core API."""

    name = "curseforge"
    dependency_key = "curseforge_slug"

    def __init__(self, token, api_key):
        """Creates the site.

        :param token: the CurseForge upload token
        :param api_key: the CurseForge Core API key
        """
        self.upload_headers = {"X-Api-Token": token}
        self.core_headers = {"x-api-key": api_key}
        self.game_versions = None

    def has(self, upload):
        names = {upload.jar.name, upload.jar.name.replace("+", "-")}
        index = 0
        while True:
            page = request("GET", f"{CURSEFORGE_CORE_API}/mods/{upload.project}/files", self.core_headers, {
                "gameVersion": upload.minecraft,
                "modLoaderType": CURSEFORGE_LOADER_TYPES[upload.loader],
                "index": index,
                "pageSize": 50,
            }, allow_404=True)
            if page is None:
                return False
            if any(file["fileName"] in names or file.get("displayName") == upload.name for file in page["data"]):
                return True
            if len(page["data"]) < 50:
                return False
            index += 50

    def game_version_ids(self, upload):
        """Finds the CurseForge game version ids of the Minecraft version, loader and environment of an upload.

        :param upload: the upload
        :return: the game version ids
        :raises PublishError: when CurseForge does not know one of them
        """
        if self.game_versions is None:
            types = {entry["id"]: entry["slug"]
                     for entry in request("GET", f"{CURSEFORGE_UPLOAD_API}/game/version-types", self.upload_headers)}
            self.game_versions = [{"id": entry["id"], "name": entry["name"], "type": types.get(entry["gameVersionTypeID"], "")}
                                  for entry in request("GET", f"{CURSEFORGE_UPLOAD_API}/game/versions", self.upload_headers)]
        minecraft = [entry["id"] for entry in self.game_versions
                     if entry["type"].startswith("minecraft-") and entry["name"] == upload.minecraft]
        loader_names = [LOADER_NAMES[loader] for loader in LOADERS[upload.loader]]
        loaders = [entry["id"] for entry in self.game_versions
                   if entry["type"] == "modloader" and entry["name"] in loader_names]
        names = CURSEFORGE_ENVIRONMENTS[upload.environment]
        environment = [entry["id"] for entry in self.game_versions
                       if entry["type"] == "environment" and entry["name"] in names]
        if len(minecraft) != 1 or len(loaders) != len(loader_names) or len(environment) != len(names):
            raise PublishError(f"CurseForge has no game version {upload.minecraft}, {' '.join(loader_names)} "
                               f"or {' '.join(names)}")
        return minecraft + loaders + environment

    def payload(self, upload):
        payload = {
            "changelog": upload.changelog,
            "changelogType": "markdown",
            "displayName": upload.name,
            "gameVersions": self.game_version_ids(upload),
            "releaseType": "release",
        }
        if upload.dependencies:
            payload["relations"] = {"projects": [
                {"slug": target, "type": "requiredDependency" if required else "optionalDependency"}
                for target, required in upload.dependencies]}
        return payload

    def upload(self, upload, payload):
        body, content_type = multipart("metadata", payload, upload.jar)
        request("POST", f"{CURSEFORGE_UPLOAD_API}/projects/{upload.project}/upload-file", self.upload_headers,
                body=body, content_type=content_type)


def open_site(name):
    """Creates the chosen site from the tokens in the environment.

    :param name: ``modrinth`` or ``curseforge``
    :return: the site, or ``None`` when its tokens are not set
    """
    if name == "modrinth":
        if os.environ.get("MODRINTH_TOKEN"):
            return Modrinth(os.environ["MODRINTH_TOKEN"])
        annotate("warning", "MODRINTH_TOKEN is not set, Modrinth is skipped")
        return None
    if os.environ.get("CURSEFORGE_TOKEN") and os.environ.get("CURSEFORGE_API_KEY"):
        return CurseForge(os.environ["CURSEFORGE_TOKEN"], os.environ["CURSEFORGE_API_KEY"])
    annotate("warning", "CURSEFORGE_TOKEN or CURSEFORGE_API_KEY is not set, CurseForge is skipped")
    return None


def plan(site, ledger, checkouts):
    """Checks every mod jar of the checkouts and lists the ones the site does not have yet.

    :param site: the site
    :param ledger: the ledger of earlier uploads
    :param checkouts: the Minecraft version checkouts
    :return: the uploads, in a stable order
    :raises PublishError: when a jar cannot be published
    """
    uploads = []
    for checkout in checkouts:
        for jar in sorted(checkout.glob("mods/*/*/build/libs/*.jar")):
            if jar.name.endswith("-sources.jar"):
                continue
            part = jar.parents[2]
            loader, mod = part.name, part.parent
            if loader not in LOADER_NAMES:
                raise PublishError(f"{jar}: unknown loader {loader}")
            properties = read_properties(mod / "gradle.properties")
            if properties.get("publish_enabled") != "true":
                annotate("notice", f"{jar.name}: {mod} has no publish_enabled=true, not published")
                continue
            project = properties.get(f"{site.name}_id")
            if not project:
                annotate("notice", f"{jar.name}: {mod} has no {site.name}_id, not published to {site.name}")
                continue

            metadata = read_metadata(jar, loader)
            environment = metadata.get("environment", "*")
            if environment not in MODRINTH_ENVIRONMENTS:
                raise PublishError(f"{jar}: unknown environment {environment}")
            mod_version = properties["mod_version"]
            changelog = read_changelog(mod / "CHANGELOG.md", mod_version)
            if not changelog:
                raise PublishError(f"{mod}/CHANGELOG.md has no section ## {mod_version}")
            minecraft = metadata["version"].partition("+")[2]
            upload = Upload(jar, project, loader, minecraft, metadata["version"],
                            f"{metadata['name']} {mod_version} ({LOADER_NAMES[loader]} {minecraft})",
                            changelog, environment)

            if ledger.has(site.name, project, jar.name):
                print(f"{jar.name}: already published to {site.name} (ledger)")
                continue
            if site.has(upload):
                print(f"{jar.name}: already on {site.name}")
                continue

            for dependency, required in [*((key, True) for key in metadata.get("depends", {})),
                                         *((key, False) for key in metadata.get("suggests", {}))]:
                if dependency in IGNORED:
                    continue
                if dependency.startswith("obsidia_"):
                    dependency_properties = checkout / "mods" / dependency.removeprefix("obsidia_") / "gradle.properties"
                    target = read_properties(dependency_properties).get(site.dependency_key) \
                        if dependency_properties.is_file() else None
                    if not target:
                        raise PublishError(f"{jar} depends on {dependency}, which has no {site.dependency_key}")
                else:
                    target = SLUGS.get(dependency)
                    if not target:
                        raise PublishError(f"{jar} depends on {dependency}, which has no entry in SLUGS of build/scripts/publish.py")
                upload.dependencies.append((site.resolve(target), required))

            uploads.append(upload)
            print(f"{jar.name}: not on {site.name} yet")
    return uploads


def main():
    """Runs the script from the command line.

    :return: the exit code
    """
    parser = argparse.ArgumentParser(description="Publishes new Obsidia mod versions to Modrinth or CurseForge.")
    parser.add_argument("--site", required=True, choices=["modrinth", "curseforge"], help="the site to publish to")
    parser.add_argument("--dry-run", action="store_true", help="check everything and print the uploads only")
    parser.add_argument("--ledger", type=Path, help="the file that records every upload")
    parser.add_argument("checkouts", nargs="+", type=Path, help="the built Minecraft version checkouts")
    arguments = parser.parse_args()

    site = open_site(arguments.site)
    if site is None:
        return 0
    ledger = Ledger(arguments.ledger)
    try:
        uploads = plan(site, ledger, arguments.checkouts)
        payloads = [site.payload(upload) for upload in uploads]
        for upload, payload in zip(uploads, payloads):
            if arguments.dry_run:
                print(f"{upload.jar.name}: would be published to {site.name} with")
                print(json.dumps(payload, indent=2))
                continue
            try:
                site.upload(upload, payload)
            except PublishError as error:
                raise PublishError(f"{upload.jar.name}: {site.name} refused the upload: {error}") from None
            ledger.add(site.name, upload.project, upload.jar.name)
            print(f"{upload.jar.name}: published to {site.name}")
    except PublishError as error:
        annotate("error", str(error))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
