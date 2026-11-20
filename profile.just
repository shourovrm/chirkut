lint:
    ./gradlew detekt ktlintCheck --configuration-cache

types:
    ./gradlew compileDebugKotlin --configuration-cache

# detekt's unused-code rules run under lint; Android lint is not a dead-code tool.
dead:
    @echo "dead code: covered by detekt (UnusedPrivateMember, UnusedParameter)"

test:
    ./gradlew testDebugUnitTest --configuration-cache

build:
    ./gradlew assembleRelease --configuration-cache

dev:
    ./gradlew installDebug --configuration-cache

# What a worker runs: compile one module, offline, nothing else.
slice-check module="app":
    ./gradlew :{{module}}:compileDebugKotlin --offline --configuration-cache
