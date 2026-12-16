#!/bin/zsh
# Checks the editor's maths on this Mac, without a phone: timing, cuts, keys, text layout, sound levels, reading and writing a project.
# Written without a test library because none is in the offline Gradle cache. First build the app once (./gradlew :app:compileDebugKotlin).
# usage: tools/editor-check/run.sh [format document] [folder with app/build]
here=${0:a:h}; root=${2:-${here:h:h}}; doc=${1:-$root/../etidy/docs/EDITOR_FORMAT.md}
G=~/.gradle/caches/modules-2/files-2.1
export JAVA_HOME=${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}
v=2.2.10
jar() { find $G/$1/$2 -name "$2-$3*.jar" ! -name '*sources*' 2>/dev/null | sort | tail -1 }
k=org.jetbrains.kotlin; x=org.jetbrains.kotlinx
compiler=$(jar $k kotlin-compiler-embeddable $v):$(jar $k kotlin-stdlib $v):$(jar $k kotlin-script-runtime $v):$(jar $k kotlin-reflect 1.6):$(jar $k kotlin-daemon-embeddable $v):$(jar $x kotlinx-coroutines-core-jvm 1):$(jar org.jetbrains annotations 13)
classes=$(find $root/app/build -type d \( -path '*compileDebugKotlin/classes' -o -path '*kotlin-classes/debug' \) | head -1)
libs=$classes:$(jar $k kotlin-stdlib $v):$(jar $x kotlinx-serialization-core-jvm 1):$(jar $x kotlinx-serialization-json-jvm 1)
out=$(mktemp -d)
$JAVA_HOME/bin/java -cp $compiler org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -nowarn -jvm-target 11 -cp $libs -d $out $here/EditorCheck.kt && $JAVA_HOME/bin/java -cp $out:$libs EditorCheckKt $doc
code=$?; rm -rf $out; exit $code
