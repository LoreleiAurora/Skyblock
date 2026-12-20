#!/bin/sh
# Validates Conventional Commit messages, one per line, on stdin.
# Single source of truth for the format; used by the commit-msg hook
# in .githooks and by the commits job in build.yml.

types='feat|fix|chore|docs|refactor|test|style|build|ci'
scopes='island|screen|mixin|assets|gradle|ci|release|deps'
pattern="^($types)(\\(($scopes)\\))?!?: .+"

status=0
while IFS= read -r line; do
    [ -z "$line" ] && continue
    case $line in
        # Merge commits carry the branch name, not a message.
        "Merge "*) continue ;;
        # git revert's auto-generated subject quotes the old one.
        'Revert "'*) continue ;;
    esac
    if ! printf '%s\n' "$line" | grep -Eq "$pattern"; then
        echo "Invalid commit message: $line"
        status=1
    fi
done

if [ $status -ne 0 ]; then
    echo ""
    echo "Expected: <type>(<scope>)?: <subject>"
    echo "Types:    feat, fix, chore, docs, refactor, test, style, build, ci"
    echo "Scopes:   island, screen, mixin, assets, gradle, ci, release, deps"
    echo 'Examples: feat(island): add nether island exit portal'
    echo '          fix(screen): clamp whitelist page size'
    echo '          chore: bump gradle wrapper'
fi
exit $status
