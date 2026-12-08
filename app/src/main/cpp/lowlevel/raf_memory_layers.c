#include "raf_memory_layers.h"
#include "../../../../../src/bootstrap/freestanding_syscalls.h"

/* Cold-path OS observation, not a logical arena/page size or ELF alignment. */
static uint32_t raf_runtime_page_size(void) {
    struct { uintptr_t type; uintptr_t value; } entry;
    int64_t fd = freestanding_open("/proc/self/auxv", O_RDONLY, 0u);
    uint32_t result = 0u; /* unavailable, not a measured zero */
    if (fd < 0) return result;
    for (uint32_t i = 0; i < 128u; ++i) {
        if (freestanding_read((int)fd, &entry, (uint32_t)sizeof(entry)) != (int64_t)sizeof(entry)) break;
        if (entry.type == 0u) break;
        if (entry.type == 6u) { /* AT_PAGESZ */
            uintptr_t v = entry.value;
            if (v >= 1024u && v <= 1048576u && (v & (v - 1u)) == 0u) result = (uint32_t)v;
            break;
        }
    }
    freestanding_close((int)fd);
    return result;
}

void raf_memory_layers_get(raf_memory_layers_t* out){
 if(!out) return;
 out->l1_state_cap=64;
 out->l2_in_buf=65536;
 out->l2_out_buf=65536;
 out->l2_jni_arena=256u*1024u;
 out->l2_bm_arena=512u*1024u;
 out->ram_note=1;
 out->cache_line=64;
 out->page_size = raf_runtime_page_size();
}
