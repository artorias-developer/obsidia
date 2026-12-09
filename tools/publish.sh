#!/usr/bin/env bash
# Uploads to Modrinth and CurseForge every mod jar of the given Minecraft version checkouts (minecraft/1.21.1 ...)
# whose version is not on that site yet; every other jar is skipped. Usage: tools/publish.sh [--dry-run] <checkout>...
# With --dry-run everything is checked and the metadata of every upload is printed, but nothing is uploaded.
#
# A mod mods/<name> is published only when its gradle.properties has publish_enabled=true, and to a site only when
# it also has modrinth_id or curseforge_id (curseforge_slug names it in the relations of the mods that depend on
# it); the version's changelog is the section "## <mod_version>" of mods/<name>/CHANGELOG.md. Dependencies come
# from the depends (required) and suggests (optional) of the jar's fabric.mod.json, or from the depends of a Quilt
# jar's quilt.mod.json (required, optional when marked so), mapped to site projects by SLUGS; its environment (* for
# client and server, client, server) becomes the environment both sites require. Every jar is checked before the first
# upload, so a missing changelog section or an unknown dependency uploads nothing; a run that failed halfway can be
# repeated and uploads only what is still missing.
#
# Environment: MODRINTH_TOKEN (Modrinth personal access token with the scopes "Create versions", "Read versions"
# and "Read projects"), CURSEFORGE_TOKEN (CurseForge upload token), CURSEFORGE_API_KEY (CurseForge Core API key, to
# list the files already uploaded; a project the Core API does not know yet, such as one still in moderation, has
# none). A site whose token is not set is skipped with a warning.

set -euo pipefail
shopt -s inherit_errexit

declare -A SLUGS=(
  [fabric-api]=fabric-api
  [azurelib]=azurelib
  [modmenu]=modmenu
  [jade]=jade
  [emi]=emi
  [jei]=jei
)
declare -A IGNORED=([minecraft]=1 [fabricloader]=1 [quilt_loader]=1 [java]=1)
declare -A CF_LOADER_TYPES=([fabric]=4 [quilt]=5)
declare -A CF_LOADER_NAMES=([fabric]=Fabric [quilt]=Quilt)
declare -A MODRINTH_ENVIRONMENTS=([*]=client_and_server [client]=client_only [server]=server_only)
declare -A CF_ENVIRONMENTS=([*]="Client Server" [client]=Client [server]=Server)

MODRINTH_API=https://api.modrinth.com/v2
CURSEFORGE_UPLOAD_API=https://minecraft.curseforge.com/api
CURSEFORGE_CORE_API=https://api.curseforge.com/v1
USER_AGENT="${GITHUB_REPOSITORY:-obsidia}/release"

fail() {
  echo "::error::$*" >&2
  exit 1
}

property() {
  sed -n "s/^$2=//p" "$1" | tr -d '\r'
}

# Prints the metadata of a mod jar in the shape of fabric.mod.json (version, name, environment, depends, suggests),
# read from quilt.mod.json for the Quilt loader
jar_metadata() {
  local jar="$1" loader="$2"
  if [ "$loader" = quilt ]; then
    unzip -p "$jar" quilt.mod.json | jq '.quilt_loader as $q
      | [$q.depends[]? | if type == "string" then {id: .} else . end] as $deps
      | {version: $q.version, name: $q.metadata.name, environment: (.minecraft.environment // "*"),
        depends: ([$deps[] | select(.optional != true) | {(.id): "*"}] | add // {}),
        suggests: ([$deps[] | select(.optional == true) | {(.id): "*"}] | add // {})}'
  else
    unzip -p "$jar" fabric.mod.json
  fi
}

modrinth() {
  curl -sSf -A "$USER_AGENT" -H "Authorization: $MODRINTH_TOKEN" "$@"
}

modrinth_project_id() {
  modrinth "$MODRINTH_API/project/$1" | jq -r .id
}

modrinth_has() {
  local project="$1" version="$2" loader="$3" minecraft="$4" versions
  versions="$(modrinth -G "$MODRINTH_API/project/$project/version" \
    --data-urlencode "loaders=[\"$loader\"]" --data-urlencode "game_versions=[\"$minecraft\"]")"
  jq --arg v "$version" 'any(.[]; .version_number == $v)' <<< "$versions"
}

curseforge_has() {
  local project="$1" file="$2" loader="$3" minecraft="$4" index=0 response status page
  while :; do
    response="$(curl -sS -A "$USER_AGENT" -H "x-api-key: $CURSEFORGE_API_KEY" -w '\n%{http_code}' \
      -G "$CURSEFORGE_CORE_API/mods/$project/files" --data-urlencode "gameVersion=$minecraft" \
      --data-urlencode "modLoaderType=${CF_LOADER_TYPES[$loader]}" --data-urlencode "index=$index" \
      --data-urlencode "pageSize=50")"
    status="${response##*$'\n'}"
    page="${response%$'\n'*}"
    if [ "$status" = 404 ]; then
      echo false
      return
    fi
    [ "$status" = 200 ] || fail "CurseForge Core API answered $status for the files of project $project"
    if [ "$(jq --arg f "$file" 'any(.data[]; .fileName == $f)' <<< "$page")" = true ]; then
      echo true
      return
    fi
    if [ "$(jq '.data | length' <<< "$page")" -lt 50 ]; then
      echo false
      return
    fi
    index=$((index + 50))
  done
}

CURSEFORGE_VERSIONS=""
curseforge_version_ids() {
  local minecraft="$1" loader="$2" environment="$3"
  if [ -z "$CURSEFORGE_VERSIONS" ]; then
    local types versions
    types="$(curl -sSf -A "$USER_AGENT" -H "X-Api-Token: $CURSEFORGE_TOKEN" "$CURSEFORGE_UPLOAD_API/game/version-types")"
    versions="$(curl -sSf -A "$USER_AGENT" -H "X-Api-Token: $CURSEFORGE_TOKEN" "$CURSEFORGE_UPLOAD_API/game/versions")"
    CURSEFORGE_VERSIONS="$(jq -c --argjson types "$types" \
      '[.[] | . as $v | ($types[] | select(.id == $v.gameVersionTypeID) | .slug) as $t | {id, name, type: $t}]' \
      <<< "$versions")"
  fi
  jq -c --arg m "$minecraft" --arg l "${CF_LOADER_NAMES[$loader]}" --arg e "${CF_ENVIRONMENTS[$environment]}" '
    [.[] | select((.type | startswith("minecraft-")) and .name == $m)] as $mc
    | [.[] | select(.type == "modloader" and .name == $l)] as $ld
    | ($e | split(" ")) as $names
    | [.[] | select(.type == "environment" and (.name | IN($names[])))] as $env
    | if ($mc | length) == 1 and ($ld | length) == 1 and ($env | length) == ($names | length)
      then [$mc[0].id, $ld[0].id] + [$env[].id]
      else error("no CurseForge game version \($m), \($l) or \($e)") end
  ' <<< "$CURSEFORGE_VERSIONS"
}

sites=()
if [ -n "${MODRINTH_TOKEN:-}" ]; then sites+=(modrinth); else echo "::warning::MODRINTH_TOKEN is not set, Modrinth is skipped"; fi
if [ -n "${CURSEFORGE_TOKEN:-}" ] && [ -n "${CURSEFORGE_API_KEY:-}" ]; then
  sites+=(curseforge)
else
  echo "::warning::CURSEFORGE_TOKEN or CURSEFORGE_API_KEY is not set, CurseForge is skipped"
fi

dry_run=false
if [ "${1:-}" = --dry-run ]; then
  dry_run=true
  shift
fi

plan="${RUNNER_TEMP:-$(mktemp -d)}/publish"
rm -rf "$plan"
mkdir -p "$plan"
count=0

for checkout in "$@"; do
  checkout="${checkout%/}"
  for jar in $(find "$checkout/mods" -path '*/build/libs/*.jar' ! -name '*-sources.jar' | sort); do
    part="$(dirname "$(dirname "$(dirname "$jar")")")"
    loader="$(basename "$part")"
    mod="$(dirname "$part")"
    [ -n "${CF_LOADER_TYPES[$loader]:-}" ] || fail "$jar: unknown loader $loader"
    if [ "$(property "$mod/gradle.properties" publish_enabled)" != true ]; then
      echo "::notice::$(basename "$jar"): $mod has no publish_enabled=true, not published"
      continue
    fi
    metadata="$(jar_metadata "$jar" "$loader")"
    version="$(jq -r .version <<< "$metadata")"
    mod_version="$(property "$mod/gradle.properties" mod_version)"
    minecraft="${version#*+}"
    environment="$(jq -r '.environment // "*"' <<< "$metadata")"
    [ -n "${MODRINTH_ENVIRONMENTS[$environment]:-}" ] || fail "$jar: unknown environment $environment"

    changelog="$(awk -v v="$mod_version" '/^## /{f=($2==v);next} f' "$mod/CHANGELOG.md" 2>/dev/null || true)"
    [ -n "$changelog" ] || fail "$mod/CHANGELOG.md has no section ## $mod_version"

    dependencies="$(jq -c '[(.depends // {} | keys[] | {id: ., type: "required"}),
      (.suggests // {} | keys[] | {id: ., type: "optional"})]' <<< "$metadata")"

    for site in "${sites[@]}"; do
      project="$(property "$mod/gradle.properties" "${site}_id")"
      if [ -z "$project" ]; then
        echo "::notice::$(basename "$jar"): $mod has no ${site}_id, not published to $site"
        continue
      fi

      if [ "$site" = modrinth ]; then
        present="$(modrinth_has "$project" "$version" "$loader" "$minecraft")"
      else
        present="$(curseforge_has "$project" "$(basename "$jar")" "$loader" "$minecraft")"
      fi
      if [ "$present" = true ]; then
        echo "$(basename "$jar"): already on $site"
        continue
      fi

      resolved="[]"
      for dependency in $(jq -c '.[]' <<< "$dependencies"); do
        id="$(jq -r .id <<< "$dependency")"
        type="$(jq -r .type <<< "$dependency")"
        [ -n "${IGNORED[$id]:-}" ] && continue
        if [[ "$id" == obsidia_* ]]; then
          key="${site}_id"
          [ "$site" = curseforge ] && key=curseforge_slug
          target="$(property "$checkout/mods/${id#obsidia_}/gradle.properties" "$key")"
          [ -n "$target" ] || fail "$jar depends on $id, which has no $key"
        else
          target="${SLUGS[$id]:-}"
          [ -n "$target" ] || fail "$jar depends on $id, which has no entry in SLUGS of tools/publish.sh"
        fi
        if [ "$site" = modrinth ]; then
          resolved="$(jq -c --arg p "$(modrinth_project_id "$target")" --arg t "$type" '. + [{project_id: $p, dependency_type: $t}]' <<< "$resolved")"
        else
          resolved="$(jq -c --arg s "$target" --arg t "${type}Dependency" '. + [{slug: $s, type: $t}]' <<< "$resolved")"
        fi
      done

      count=$((count + 1))
      jq -n --arg site "$site" --arg project "$project" --arg jar "$jar" --arg loader "$loader" \
        --arg minecraft "$minecraft" --arg version "$version" --arg changelog "$changelog" \
        --arg environment "$environment" \
        --arg name "$(jq -r .name <<< "$metadata") $mod_version (${CF_LOADER_NAMES[$loader]} $minecraft)" \
        --argjson dependencies "$resolved" \
        '{$site, $project, $jar, $loader, $minecraft, $version, $changelog, $environment, $name, $dependencies}' \
        > "$plan/$count.json"
      echo "$(basename "$jar"): not on $site yet"
    done
  done
done

for entry in $(ls "$plan" | sort -n); do
  entry="$plan/$entry"
  site="$(jq -r .site "$entry")"
  jar="$(jq -r .jar "$entry")"
  if [ "$site" = modrinth ]; then
    jq --arg environment "${MODRINTH_ENVIRONMENTS[$(jq -r .environment "$entry")]}" \
      '{name, version_number: .version, changelog, dependencies, game_versions: [.minecraft], version_type: "release",
      loaders: [.loader], featured: true, project_id: .project, file_parts: ["file"], primary_file: "file",
      $environment}' "$entry" > "$entry.data"
  else
    jq --argjson versions "$(curseforge_version_ids "$(jq -r .minecraft "$entry")" "$(jq -r .loader "$entry")" \
      "$(jq -r .environment "$entry")")" \
      '{changelog, changelogType: "markdown", displayName: .name, gameVersions: $versions, releaseType: "release",
      relations: {projects: .dependencies}} | if .relations.projects == [] then del(.relations) else . end' "$entry" > "$entry.data"
  fi
  if [ "$dry_run" = true ]; then
    echo "$(basename "$jar"): would be published to $site with"
    jq . "$entry.data"
    continue
  fi
  if [ "$site" = modrinth ]; then
    uploaded=true
    curl -sS --fail-with-body -A "$USER_AGENT" -H "Authorization: $MODRINTH_TOKEN" -o "$entry.response" \
      -X POST "$MODRINTH_API/version" -F "data=<$entry.data;type=application/json" \
      -F "file=@$jar;type=application/java-archive" || uploaded=false
  else
    uploaded=true
    curl -sS --fail-with-body -A "$USER_AGENT" -H "X-Api-Token: $CURSEFORGE_TOKEN" -o "$entry.response" -X POST \
      "$CURSEFORGE_UPLOAD_API/projects/$(jq -r .project "$entry")/upload-file" \
      -F "metadata=<$entry.data;type=application/json" -F "file=@$jar;type=application/java-archive" || uploaded=false
  fi
  [ "$uploaded" = true ] || fail "$(basename "$jar"): $site refused the upload: $(cat "$entry.response" 2>/dev/null)"
  echo "$(basename "$jar"): published to $site"
done
