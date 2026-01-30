#!/bin/bash

set -e

HOOKS_DIR=".githooks"
GIT_HOOKS_DIR=".git/hooks/"

if [ ! -d "$GIT_HOOKS_DIR" ]; then
  echo "Not a git repository"
fi

for hook in "$HOOKS_DIR"/*; do
  hook_name=$(basename "$hook")
  cp "$hook" "$GIT_HOOKS_DIR/$hook_name"
  chmod +x "$GIT_HOOKS_DIR/$hook_name"
  echo "Installed hook: $hook_name"
done

echo "Git hooks insatlled"
