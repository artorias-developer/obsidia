GRADLE_JAVA_HOME ?= $(HOME)/.jdks/openjdk-25.0.2
GRADLE = cd build && JAVA_HOME=$(GRADLE_JAVA_HOME) ./gradlew

.PHONY: \
	branches-local-delete b\:l\:d \
	gradle-build g\:b \
	run-fabric-client r\:f\:c \
	run-fabric-server r\:f\:s \
	run-quilt-client r\:q\:c \
	run-quilt-server r\:q\:s \
	run-neoforge-client r\:n\:c \
	run-neoforge-server r\:n\:s \
	run-core-datagen r\:c\:d \
	run-siege-datagen r\:s\:d \
	run-torture-datagen r\:t\:d \
	run-furniture-datagen r\:f\:d

branches-local-delete:
	git branch --format="%(refname:short)" | grep -vE "^[0-9]+(\.[0-9]+)+$$" | xargs -r git branch -D
b\:l\:d: branches-local-delete

gradle-build:
	$(GRADLE) build
g\:b: gradle-build

run-fabric-client:
	$(GRADLE) :loaders:fabric:runClient
r\:f\:c: run-fabric-client

run-fabric-server:
	$(GRADLE) :loaders:fabric:runServer
r\:f\:s: run-fabric-server

run-quilt-client:
	$(GRADLE) :loaders:quilt:runQuiltClient
r\:q\:c: run-quilt-client

run-quilt-server:
	$(GRADLE) :loaders:quilt:runQuiltServer
r\:q\:s: run-quilt-server

run-neoforge-client:
	$(GRADLE) :loaders:neoforge:runNeoforgeClient
r\:n\:c: run-neoforge-client

run-neoforge-server:
	$(GRADLE) :loaders:neoforge:runNeoforgeServer
r\:n\:s: run-neoforge-server

run-core-datagen:
	$(GRADLE) :mods:core:fabric:runDatagen
r\:c\:d: run-core-datagen

run-siege-datagen:
	$(GRADLE) :mods:siege:fabric:runDatagen
r\:s\:d: run-siege-datagen

run-torture-datagen:
	$(GRADLE) :mods:torture:fabric:runDatagen
r\:t\:d: run-torture-datagen

run-furniture-datagen:
	$(GRADLE) :mods:furniture:fabric:runDatagen
r\:f\:d: run-furniture-datagen
