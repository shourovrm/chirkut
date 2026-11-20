lint:
    npx oxlint@^1.37 --deny-warnings

types:
    npx tsc --noEmit

dead:
    npx knip

test:
    npx vitest run

build:
    npm run build --if-present

dev:
    npm run dev

# What a worker runs: typecheck plus the tests under one path.
slice-check path="src":
    npx tsc --noEmit && npx vitest run {{path}}
