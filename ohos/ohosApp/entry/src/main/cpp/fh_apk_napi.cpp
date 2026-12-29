#include <napi/native_api.h>
#include <string>

extern "C" {
char *fh_package_job(const char *args);
char *fh_dex_java(const char *path, const char *descriptor, const char *output);
char *fh_dex_index(const char *path);
char *fh_dex_disasm(const char *path, const char *descriptor);
char *fh_dex_disasm_smali(const char *path, const char *descriptor);
char *fh_apk_info(const char *path);
char *fh_axml_text(const char *path);
char *fh_arsc_text(const char *path);
char *fh_smali_assemble(const char *smali_text, const char *out_path);
char *fh_abc_info(const char *path);
char *fh_abc_disasm(const char *path, const char *filter);
char *fh_abc_export(const char *path, const char *out_path);
char *fh_abc_assemble(const char *pa_path, const char *out_path);
char *fh_abc_methods(const char *path, const char *filter);
char *fh_abc_patch(const char *path, const char *patches, const char *out_path);
char *fh_extract_member(const char *path, const char *member, const char *output);
void fh_free_string(char *ptr);
}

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

static napi_value jsonResult(napi_env env, char *raw) {
    napi_value result;
    if (raw == nullptr) {
        napi_create_string_utf8(env, "{\"ok\":false,\"message\":\"native error\"}", NAPI_AUTO_LENGTH, &result);
    } else {
        napi_create_string_utf8(env, raw, NAPI_AUTO_LENGTH, &result);
        fh_free_string(raw);
    }
    return result;
}

struct PackageWork {
    bool packageJob = false;
    std::string path, descriptor, output;
    napi_async_work work = nullptr;
    napi_deferred promise = nullptr;
    char *result = nullptr;
};

static void RunPackageWork(napi_env, void *data) {
    auto *job = static_cast<PackageWork *>(data);
    job->result = job->packageJob ? fh_package_job(job->path.c_str()) : fh_dex_java(job->path.c_str(), job->descriptor.c_str(), job->output.c_str());
}

static void FinishPackageWork(napi_env env, napi_status, void *data) {
    auto *job = static_cast<PackageWork *>(data);
    napi_resolve_deferred(env, job->promise, jsonResult(env, job->result));
    if (job->work) napi_delete_async_work(env, job->work);
    delete job;
}

static napi_value QueuePackageWork(napi_env env, napi_callback_info info, bool packageJob) {
    size_t argc = 3;
    napi_value args[3], promise, name;
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc != (packageJob ? 1 : 3)) {
        napi_throw_type_error(env, nullptr, "Invalid native request");
        return nullptr;
    }
    auto *job = new PackageWork();
    job->path = readNapiString(env, args[0]);
    job->packageJob = packageJob;
    if (!packageJob) {
        job->descriptor = readNapiString(env, args[1]);
        job->output = readNapiString(env, args[2]);
    }
    if (napi_create_promise(env, &job->promise, &promise) != napi_ok) {
        delete job;
        return nullptr;
    }
    if (napi_create_string_utf8(env, "PackageWork", NAPI_AUTO_LENGTH, &name) != napi_ok ||
        napi_create_async_work(env, nullptr, name, RunPackageWork, FinishPackageWork, job, &job->work) != napi_ok ||
        napi_queue_async_work(env, job->work) != napi_ok) {
        FinishPackageWork(env, napi_generic_failure, job);
    }
    return promise;
}

static napi_value FhPackageJob(napi_env env, napi_callback_info info) {
    return QueuePackageWork(env, info, true);
}

static napi_value FhDexJava(napi_env env, napi_callback_info info) {
    return QueuePackageWork(env, info, false);
}

static napi_value FhDexInfo(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return jsonResult(env, nullptr);
    }
    return jsonResult(env, fh_dex_index(readNapiString(env, args[0]).c_str()));
}

static napi_value FhDexDisasm(napi_env env, napi_callback_info info) {
    size_t argc = 2;
    napi_value args[2] = {nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 2) {
        return jsonResult(env, nullptr);
    }
    std::string path = readNapiString(env, args[0]);
    std::string desc = readNapiString(env, args[1]);
    return jsonResult(env, fh_dex_disasm(path.c_str(), desc.c_str()));
}

static napi_value FhDexDisasmSmali(napi_env env, napi_callback_info info) {
    size_t argc = 2;
    napi_value args[2] = {nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 2) {
        return jsonResult(env, nullptr);
    }
    std::string path = readNapiString(env, args[0]);
    std::string desc = readNapiString(env, args[1]);
    return jsonResult(env, fh_dex_disasm_smali(path.c_str(), desc.c_str()));
}

static napi_value FhApkInfo(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return jsonResult(env, nullptr);
    }
    return jsonResult(env, fh_apk_info(readNapiString(env, args[0]).c_str()));
}

static napi_value FhAxmlText(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return jsonResult(env, nullptr);
    }
    return jsonResult(env, fh_axml_text(readNapiString(env, args[0]).c_str()));
}

static napi_value FhArscText(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return jsonResult(env, nullptr);
    }
    return jsonResult(env, fh_arsc_text(readNapiString(env, args[0]).c_str()));
}

static napi_value FhAbcInfo(napi_env env, napi_callback_info info) {
    size_t argc = 1;
    napi_value args[1] = {nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return jsonResult(env, nullptr);
    }
    return jsonResult(env, fh_abc_info(readNapiString(env, args[0]).c_str()));
}

static napi_value FhAbcDisasm(napi_env env, napi_callback_info info) {
    size_t argc = 2;
    napi_value args[2] = {nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return jsonResult(env, nullptr);
    }
    std::string path = readNapiString(env, args[0]);
    std::string filter = argc >= 2 ? readNapiString(env, args[1]) : "";
    return jsonResult(env, fh_abc_disasm(path.c_str(), filter.c_str()));
}

static napi_value FhAbcExport(napi_env env, napi_callback_info info) {
    size_t argc = 2;
    napi_value args[2] = {nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 2) {
        return jsonResult(env, nullptr);
    }
    std::string path = readNapiString(env, args[0]);
    std::string out = readNapiString(env, args[1]);
    return jsonResult(env, fh_abc_export(path.c_str(), out.c_str()));
}

static napi_value FhAbcAssemble(napi_env env, napi_callback_info info) {
    size_t argc = 2;
    napi_value args[2] = {nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 2) {
        return jsonResult(env, nullptr);
    }
    std::string pa = readNapiString(env, args[0]);
    std::string out = readNapiString(env, args[1]);
    return jsonResult(env, fh_abc_assemble(pa.c_str(), out.c_str()));
}

static napi_value FhAbcMethods(napi_env env, napi_callback_info info) {
    size_t argc = 2;
    napi_value args[2] = {nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 1) {
        return jsonResult(env, nullptr);
    }
    std::string path = readNapiString(env, args[0]);
    std::string filter = argc >= 2 ? readNapiString(env, args[1]) : "";
    return jsonResult(env, fh_abc_methods(path.c_str(), filter.c_str()));
}

static napi_value FhAbcPatch(napi_env env, napi_callback_info info) {
    size_t argc = 3;
    napi_value args[3] = {nullptr, nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 2) {
        return jsonResult(env, nullptr);
    }
    std::string path = readNapiString(env, args[0]);
    std::string patches = readNapiString(env, args[1]);
    std::string out = argc >= 3 ? readNapiString(env, args[2]) : "";
    return jsonResult(env, fh_abc_patch(path.c_str(), patches.c_str(), out.c_str()));
}

static napi_value FhExtractMember(napi_env env, napi_callback_info info) {
    size_t argc = 3;
    napi_value args[3] = {nullptr, nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 3) {
        return jsonResult(env, nullptr);
    }
    std::string path = readNapiString(env, args[0]);
    std::string member = readNapiString(env, args[1]);
    std::string out = readNapiString(env, args[2]);
    return jsonResult(env, fh_extract_member(path.c_str(), member.c_str(), out.c_str()));
}

static napi_value FhSmaliAssemble(napi_env env, napi_callback_info info) {
    size_t argc = 2;
    napi_value args[2] = {nullptr, nullptr};
    if (napi_get_cb_info(env, info, &argc, args, nullptr, nullptr) != napi_ok || argc < 2) {
        return jsonResult(env, nullptr);
    }
    std::string smali = readNapiString(env, args[0]);
    std::string path = readNapiString(env, args[1]);
    return jsonResult(env, fh_smali_assemble(smali.c_str(), path.c_str()));
}

void RegisterFhApkNapi(napi_env env, napi_value exports) {
    napi_property_descriptor desc[] = {
        {"fhPackageJob", nullptr, FhPackageJob, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhDexJava", nullptr, FhDexJava, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhDexInfo", nullptr, FhDexInfo, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhDexDisasm", nullptr, FhDexDisasm, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhDexDisasmSmali", nullptr, FhDexDisasmSmali, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhApkInfo", nullptr, FhApkInfo, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhAxmlText", nullptr, FhAxmlText, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhArscText", nullptr, FhArscText, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhSmaliAssemble", nullptr, FhSmaliAssemble, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhAbcInfo", nullptr, FhAbcInfo, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhAbcDisasm", nullptr, FhAbcDisasm, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhAbcExport", nullptr, FhAbcExport, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhAbcMethods", nullptr, FhAbcMethods, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhAbcPatch", nullptr, FhAbcPatch, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhAbcAssemble", nullptr, FhAbcAssemble, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"fhExtractMember", nullptr, FhExtractMember, nullptr, nullptr, nullptr, napi_default, nullptr},
    };
    napi_define_properties(env, exports, sizeof(desc) / sizeof(desc[0]), desc);
}
