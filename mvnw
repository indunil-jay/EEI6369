#!/bin/sh
# ----------------------------------------------------------------------------
# Licensed to the Apache Software Foundation (ASF) under one
# or more contributor license agreements.  See the NOTICE file
# distributed with this work for additional information
# regarding copyright ownership.  The ASF licenses this file
# to you under the Apache License, Version 2.0 (the
# "License"); you may not use this file except in compliance
# with the License.  You may obtain a copy of the License at
#
#    https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing,
# software distributed under the License is distributed on an
# "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
# KIND, either express or implied.  See the License for the
# specific language governing permissions and limitations
# under the License.
# ----------------------------------------------------------------------------

# ----------------------------------------------------------------------------
# Maven Start Up Batch script
#
# Required ENV Vars:
# ------------------
#   JAVA_HOME - location of a JDK home dir
#
# Optional ENV Vars
# -----------------
#   MAVEN_OPTS - parameters to pass to the Java VM when running Maven
#     e.g. to debug Maven itself, use
#       set MAVEN_OPTS=-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=8000
# ----------------------------------------------------------------------------

WRAPPER_JAR=".mvn/wrapper/maven-wrapper.jar"
WRAPPER_PROPERTIES=".mvn/wrapper/maven-wrapper.properties"

die() {
    echo "$*" >&2
    exit 1
}

if [ -z "$JAVA_HOME" ]; then
    if [ -x "$(command -v java)" ]; then
        JAVACMD="java"
    else
        die "Error: JAVA_HOME is not set and no 'java' command could be found in your PATH."
    fi
else
    JAVACMD="$JAVA_HOME/bin/java"
fi

if [ ! -f "$WRAPPER_JAR" ]; then
    wrapperUrl=$(sed -n 's/^wrapperUrl=\(.*\)/\1/p' < "$WRAPPER_PROPERTIES")
    if command -v curl >/dev/null 2>&1; then
        curl -o "$WRAPPER_JAR" "$wrapperUrl" -f -L || die "Error: Failed to download maven-wrapper.jar"
    elif command -v wget >/dev/null 2>&1; then
        wget -O "$WRAPPER_JAR" "$wrapperUrl" || die "Error: Failed to download maven-wrapper.jar"
    else
        die "Error: Neither curl nor wget was found to download maven-wrapper.jar"
    fi
fi

exec "$JAVACMD" $MAVEN_OPTS -classpath "$WRAPPER_JAR" \
    "-Dmaven.multiModuleProjectDirectory=$(pwd)" \
    org.apache.maven.wrapper.MavenWrapperMain "$@"
