#include <hilog/log.h>
#include <rawfile/raw_file_manager.h>
#include <napi/native_api.h>
#include <string>
#include "thirdparty/biz_entry/libshared_api.h"

static std::string g_font_path;
static std::string g_cache_dir;
static std::string g_resfile_dir;
static NativeResourceManager *g_resource_manager = nullptr;

void RegisterFhApkNapi(napi_env env, napi_value exports);

static std::string readNapiString(napi_env env, napi_value value) {
    size_t length = 0;
    if (napi_get_value_string_utf8(env, value, nullptr, 0, &length) != napi_ok) {
        return "";
    }
    std::string buffer(length, '\0');
    size_t written = 0;
    if (napi_get_value_string_utf8(env, value, buffer.data(), length + 1, &written) != napi_ok) {
        return "";
    }
    buffer.resize(written);
    return buffer;
}

static napi_value SetResourceManager(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return nullptr;
    }
    if (g_resource_manager == nullptr) {
        g_resource_manager = OH_ResourceManager_InitNativeResourceManager(env, args[0]);
    }
    return nullptr;
}

static napi_value SetFontPath(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) == napi_ok && argc >= 1) {
        g_font_path = readNapiString(env, args[0]);
    }
    return nullptr;
}

static napi_value SetCacheDir(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) == napi_ok && argc >= 1) {
        g_cache_dir = readNapiString(env, args[0]);
    }
    return nullptr;
}

static napi_value SetResfileDir(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) == napi_ok && argc >= 1) {
        g_resfile_dir = readNapiString(env, args[0]);
    }
    return nullptr;
}

static napi_value InitKuikly(napi_env env, napi_callback_info info) {
    auto api = libshared_symbols();
    int handler = api->kotlin.root.initKuikly();
    napi_value result;
    napi_create_int32(env, handler, &result);
    return result;
}

EXTERN_C_START
static napi_value Init(napi_env env, napi_value exports) {
    napi_property_descriptor desc[] = {
        {"initKuikly", nullptr, InitKuikly, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setFontPath", nullptr, SetFontPath, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setCacheDir", nullptr, SetCacheDir, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setResfileDir", nullptr, SetResfileDir, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setResourceManager", nullptr, SetResourceManager, nullptr, nullptr, nullptr, napi_default, nullptr},
    };
    napi_define_properties(env, exports, sizeof(desc) / sizeof(desc[0]), desc);
    RegisterFhApkNapi(env, exports);
    return exports;
}
EXTERN_C_END

static napi_module entry_module = {
    .nm_version = 1,
    .nm_flags = 0,
    .nm_filename = nullptr,
    .nm_register_func = Init,
    .nm_modname = "kuikly_entry",
    .nm_priv = static_cast<void *>(0),
    .reserved = {0},
};

extern "C" __attribute__((constructor)) void RegisterKuiklyEntryModule(void) {
    napi_module_register(&entry_module);
}
