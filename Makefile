SRC_DIR := src/main/java
BUILD_DIR := build/classes
JAR := build/jasthon.jar
SOURCES := $(shell find $(SRC_DIR) -name '*.java')

.PHONY: all jar test clean install

all: jar

jar: $(SOURCES)
	@mkdir -p $(BUILD_DIR)
	javac --release 21 -encoding UTF-8 -d $(BUILD_DIR) $(SOURCES)
	jar cfe $(JAR) dev.jasthon.Main -C $(BUILD_DIR) .
	@chmod +x jasthon build.sh tests/run_tests.sh 2>/dev/null || true
	@echo "Built $(JAR) successfully!"

test: jar
	bash tests/run_tests.sh

install: jar
	install -d /usr/local/lib/jasthon
	install -m 644 $(JAR) /usr/local/lib/jasthon/jasthon.jar
	printf '#!/usr/bin/env bash\nexec java -jar /usr/local/lib/jasthon/jasthon.jar "$$@"\n' > /usr/local/bin/jasthon
	chmod +x /usr/local/bin/jasthon
	@echo "Installed jasthon to /usr/local/bin/jasthon"

clean:
	rm -rf build
