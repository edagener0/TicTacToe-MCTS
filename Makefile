# Tic-Tac-Toe with Monte Carlo Tree Search
# Author: Martim Neves
#
# Run `make help` to see every target.

JAVAC   ?= javac
JAVA    ?= java
JAVADOC ?= javadoc
RELEASE ?= 21

SRC_DIR      := src
TEST_DIR     := test
BUILD_DIR    := build
CLASSES_DIR  := $(BUILD_DIR)/classes
TEST_CLASSES := $(BUILD_DIR)/test-classes
DOC_DIR      := $(BUILD_DIR)/javadoc
COVERAGE_DIR := $(BUILD_DIR)/coverage
LIB_DIR      := lib

JUNIT_VERSION  := 6.0.1
JACOCO_VERSION := 0.8.14
MAVEN_CENTRAL  := https://repo1.maven.org/maven2

JUNIT_JAR        := $(LIB_DIR)/junit-platform-console-standalone-$(JUNIT_VERSION).jar
JACOCO_AGENT_JAR := $(LIB_DIR)/jacocoagent-$(JACOCO_VERSION).jar
JACOCO_CLI_JAR   := $(LIB_DIR)/jacococli-$(JACOCO_VERSION).jar
JACOCO_EXEC      := $(BUILD_DIR)/jacoco.exec

SOURCES      := $(wildcard $(SRC_DIR)/*.java)
TEST_SOURCES := $(wildcard $(TEST_DIR)/*.java)

# Time budget of MCTS per move, in milliseconds (make play TIME=500).
TIME  ?= 1000
# Games per match-up and MCTS time per move of the experiment (make experiment GAMES=100 EXP_TIME=50).
GAMES    ?= 50
EXP_TIME ?= 100

# Custom Javadoc tags for pre- and postconditions.
DOC_TAGS := -tag pre:a:"Precondition:" -tag post:a:"Postcondition:"

# Name of the submission archive (make zip).
ZIP_NAME ?= MCTS-PL1-G08

# LaTeX report (make report).
PDFLATEX   ?= pdflatex
REPORT_DIR := docs/relatorio
REPORT_OUT := $(BUILD_DIR)/report
REPORT_PDF := docs/relatorio.pdf

.PHONY: all help compile play run experiment analysis test coverage javadoc report zip deps clean distclean

all: compile

help:
	@echo "Targets:"
	@echo "  make compile      Compile the sources into $(CLASSES_DIR)"
	@echo "  make play         Play against MCTS in the console (TIME=$(TIME) ms per move)"
	@echo "  make experiment   Run MCTS vs random and MCTS vs MCTS (GAMES=$(GAMES), EXP_TIME=$(EXP_TIME) ms)"
	@echo "  make analysis     Run every experiment of the report (a few minutes); tables in $(BUILD_DIR)/analysis.md"
	@echo "  make test         Compile and run the JUnit test suite"
	@echo "  make coverage     Run the tests with JaCoCo; report in $(COVERAGE_DIR)/index.html"
	@echo "  make javadoc      Generate the Javadoc in $(DOC_DIR)/index.html"
	@echo "  make report       Compile the LaTeX report into $(REPORT_PDF) (needs pdflatex)"
	@echo "  make zip          Build the submission archive $(BUILD_DIR)/$(ZIP_NAME).zip"
	@echo "  make deps         Download JUnit and JaCoCo into $(LIB_DIR)/"
	@echo "  make clean        Delete $(BUILD_DIR)/"
	@echo "  make distclean    Delete $(BUILD_DIR)/ and $(LIB_DIR)/"

# ---------------------------------------------------------------- build

compile: $(CLASSES_DIR)/.compiled

$(CLASSES_DIR)/.compiled: $(SOURCES)
	@mkdir -p $(CLASSES_DIR)
	$(JAVAC) --release $(RELEASE) -Xlint:all -d $(CLASSES_DIR) $(SOURCES)
	@touch $@

play run: compile
	$(JAVA) -cp $(CLASSES_DIR) Console $(TIME)

experiment: compile
	$(JAVA) -cp $(CLASSES_DIR) Experiment $(GAMES) $(EXP_TIME)

# Every experiment of the report's analysis, as Markdown tables (ANALYSIS_ARGS=quick for a fast run).
ANALYSIS_ARGS ?=
analysis: compile
	$(JAVA) -cp $(CLASSES_DIR) Analysis $(ANALYSIS_ARGS) | tee $(BUILD_DIR)/analysis.md

# ---------------------------------------------------------------- dependencies

deps: $(JUNIT_JAR) $(JACOCO_AGENT_JAR) $(JACOCO_CLI_JAR)

$(JUNIT_JAR):
	@mkdir -p $(LIB_DIR)
	curl -fsSL -o $@ $(MAVEN_CENTRAL)/org/junit/platform/junit-platform-console-standalone/$(JUNIT_VERSION)/junit-platform-console-standalone-$(JUNIT_VERSION).jar

$(JACOCO_AGENT_JAR):
	@mkdir -p $(LIB_DIR)
	curl -fsSL -o $@ $(MAVEN_CENTRAL)/org/jacoco/org.jacoco.agent/$(JACOCO_VERSION)/org.jacoco.agent-$(JACOCO_VERSION)-runtime.jar

$(JACOCO_CLI_JAR):
	@mkdir -p $(LIB_DIR)
	curl -fsSL -o $@ $(MAVEN_CENTRAL)/org/jacoco/org.jacoco.cli/$(JACOCO_VERSION)/org.jacoco.cli-$(JACOCO_VERSION)-nodeps.jar

# ---------------------------------------------------------------- tests

$(TEST_CLASSES)/.compiled: $(TEST_SOURCES) $(CLASSES_DIR)/.compiled $(JUNIT_JAR)
	@mkdir -p $(TEST_CLASSES)
	$(JAVAC) --release $(RELEASE) -d $(TEST_CLASSES) -cp $(CLASSES_DIR):$(JUNIT_JAR) $(TEST_SOURCES)
	@touch $@

test: $(TEST_CLASSES)/.compiled
	$(JAVA) -jar $(JUNIT_JAR) execute --disable-banner \
		--class-path $(CLASSES_DIR):$(TEST_CLASSES) --scan-class-path $(TEST_CLASSES)

coverage: $(TEST_CLASSES)/.compiled $(JACOCO_AGENT_JAR) $(JACOCO_CLI_JAR)
	@rm -rf $(JACOCO_EXEC) $(COVERAGE_DIR)
	@mkdir -p $(COVERAGE_DIR)
	$(JAVA) -javaagent:$(JACOCO_AGENT_JAR)=destfile=$(JACOCO_EXEC) -jar $(JUNIT_JAR) execute \
		--disable-banner --details=summary \
		--class-path $(CLASSES_DIR):$(TEST_CLASSES) --scan-class-path $(TEST_CLASSES)
	$(JAVA) -jar $(JACOCO_CLI_JAR) report $(JACOCO_EXEC) --classfiles $(CLASSES_DIR) \
		--sourcefiles $(SRC_DIR) --html $(COVERAGE_DIR) --csv $(COVERAGE_DIR)/coverage.csv
	@echo
	@echo "Coverage per class (missed/covered):"
	@awk -F, 'NR > 1 { printf "  %-22s instructions %4d/%-4d branches %3d/%-3d lines %3d/%d\n", $$3, $$4, $$5, $$6, $$7, $$8, $$9 }' $(COVERAGE_DIR)/coverage.csv
	@echo "HTML report: $(COVERAGE_DIR)/index.html"

# ---------------------------------------------------------------- docs

javadoc:
	@mkdir -p $(DOC_DIR)
	$(JAVADOC) -quiet -package -author $(DOC_TAGS) -d $(DOC_DIR) $(SOURCES)
	@echo "Javadoc: $(DOC_DIR)/index.html"

# ---------------------------------------------------------------- report

# Run pdflatex three times so the table of contents and references settle.
report: $(REPORT_PDF)

$(REPORT_PDF): $(REPORT_DIR)/relatorio.tex
	@mkdir -p $(REPORT_OUT)
	@for pass in 1 2 3; do \
		echo "pdflatex (pass $$pass)"; \
		(cd $(REPORT_DIR) && $(PDFLATEX) -interaction=nonstopmode -halt-on-error -file-line-error \
			-output-directory=$(CURDIR)/$(REPORT_OUT) relatorio.tex > /dev/null) \
			|| { grep -A5 -E '^(/|\.).*:[0-9]+:|^!' $(REPORT_OUT)/relatorio.log | head -40; exit 1; }; \
	done
	cp $(REPORT_OUT)/relatorio.pdf $@
	@echo "Report: $@"

# ---------------------------------------------------------------- submission

# Report (PDF and LaTeX source), README, code, tests, Makefile and the generated Javadoc.
zip: javadoc
	@rm -f $(BUILD_DIR)/$(ZIP_NAME).zip
	@rm -rf $(BUILD_DIR)/$(ZIP_NAME)
	@mkdir -p $(BUILD_DIR)/$(ZIP_NAME)
	cp -r README.md Makefile $(SRC_DIR) $(TEST_DIR) $(BUILD_DIR)/$(ZIP_NAME)/
	mkdir -p $(BUILD_DIR)/$(ZIP_NAME)/docs
	cp -r $(REPORT_DIR) $(BUILD_DIR)/$(ZIP_NAME)/docs/
	if [ -f $(REPORT_PDF) ]; then cp $(REPORT_PDF) $(BUILD_DIR)/$(ZIP_NAME)/docs/; \
	else echo "Warning: $(REPORT_PDF) not found; run make report first."; fi
	cp -r $(DOC_DIR) $(BUILD_DIR)/$(ZIP_NAME)/javadoc
	cd $(BUILD_DIR) && zip -qr $(ZIP_NAME).zip $(ZIP_NAME)
	@rm -rf $(BUILD_DIR)/$(ZIP_NAME)
	@echo "Archive: $(BUILD_DIR)/$(ZIP_NAME).zip"

# ---------------------------------------------------------------- cleanup

clean:
	rm -rf $(BUILD_DIR)

distclean: clean
	rm -rf $(LIB_DIR)
