GRADLE_JAVA_HOME ?= $(HOME)/.jdks/openjdk-25.0.2
GRADLE = JAVA_HOME=$(GRADLE_JAVA_HOME) ./gradlew

.PHONY: \
	branches-local-delete b\:l\:d \
	gradle-build g\:b \
	run-client r\:c \
	run-server r\:s

branches-local-delete:
	git branch --format="%(refname:short)" | grep -vE "^[0-9]+(\.[0-9]+)+$$" | xargs -r git branch -D
b\:l\:d: branches-local-delete

gradle-build:
	$(GRADLE) build
g\:b: gradle-build

run-client:
	$(GRADLE) runClient
r\:c: run-client

run-server:
	$(GRADLE) runServer
r\:s: run-server
