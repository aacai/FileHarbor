#!/bin/bash
export PATH=/home/ubuntu/.cargo/bin:$PATH
cd /home/ubuntu/fh_apk_rs
cat > /tmp/test_patch.c <<'EOF'
#include <stdio.h>
#include <string.h>
extern char* fh_abc_methods(const char*, const char*);
extern char* fh_abc_patch(const char*, const char*, const char*);
extern char* fh_free_string(char*);
int main(int argc, char** argv) {
  char* r = fh_abc_methods(argv[1], "func_main_0");
  printf("METHODS: %.600s\n", r?r:"null");
  fh_free_string(r);
  // patch one byte at offset 3774837 -> value (orig ^ 1), write to /tmp/patched.abc
  r = fh_abc_patch(argv[1], "3774837=0", "/tmp/patched.abc");
  printf("PATCH: %s\n", r?r:"null");
  fh_free_string(r);
  return 0;
}
EOF
gcc /tmp/test_patch.c target/release/libfh_apk_rs.a -lpthread -ldl -lm -o /tmp/test_patch
/tmp/test_patch /mnt/c/Users/Administrator/modules.abc
echo "== diff byte count =="
python3 - <<'PY'
a=open('/mnt/c/Users/Administrator/modules.abc','rb').read()
b=open('/tmp/patched.abc','rb').read()
diffs=[i for i in range(len(a)) if a[i]!=b[i]]
print("len", len(a), len(b), "diffs", len(diffs), diffs[:10])
PY
