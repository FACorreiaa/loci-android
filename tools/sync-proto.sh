#!/usr/bin/env bash
# Vendors the .proto files from the loci-connect-proto tag in core/proto/PROTO_VERSION.
#
#   tools/sync-proto.sh           sync to the pinned tag
#   tools/sync-proto.sh v5.66.0   move the pin, then sync
#
# The Kotlin and Java are generated at build time and never committed: they are 28 MB.
# Each file gets its Java options here because the source repo sets none. The outer class is named
# <File>Proto: by default apikey.proto makes Apikey.java, which overwrites the message ApiKey.java on a Mac.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
module="$root/core/proto"
[ $# -gt 0 ] && echo "$1" > "$module/PROTO_VERSION"
tag="$(cat "$module/PROTO_VERSION")"

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
# Only proto/ and the root files: the repo's generated code makes a full download over 25 MB.
git clone --quiet --depth 1 --branch "$tag" --filter=blob:none --sparse \
  -c advice.detachedHead=false https://github.com/FACorreiaa/loci-connect-proto.git "$work/src"
git -C "$work/src" sparse-checkout set proto

rm -rf "$module/src/main/proto" "$module/imports"
mkdir -p "$module/src/main/proto"
(cd "$work/src/proto" && find . -name '*.proto' | sort) | while read -r file; do
  out="$module/src/main/proto/$file"
  mkdir -p "$(dirname "$out")"
  outer="$(basename "$file" .proto | awk -F_ '{ for (i = 1; i <= NF; i++) printf "%s%s", toupper(substr($i, 1, 1)), substr($i, 2) }')Proto"
  awk -v outer="$outer" '{ print }
    /^package / && !done {
      name = $2; sub(/;.*/, "", name)
      print ""
      print "option java_multiple_files = true;"
      print "option java_package = \"com.fernandocorreia.proto." name "\";"
      print "option java_outer_classname = \"" outer "\";"
      done = 1
    }' "$work/src/proto/$file" > "$out"
done

# Only imported, never generated: javalite drops the validation options.
commit="$(awk '/name: buf.build\/bufbuild\/protovalidate/ { getline; print $2 }' "$work/src/buf.lock")"
buf export "buf.build/bufbuild/protovalidate:$commit" --path buf/validate/validate.proto -o "$module/imports" --timeout 60s
echo "synced $tag: $(find "$module/src/main/proto" -name '*.proto' | wc -l | tr -d ' ') files"
