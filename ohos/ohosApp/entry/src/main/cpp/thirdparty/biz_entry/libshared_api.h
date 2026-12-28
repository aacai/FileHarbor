#ifndef KONAN_LIBSHARED_H
#define KONAN_LIBSHARED_H
#ifdef __cplusplus
extern "C" {
#endif
#ifdef __cplusplus
typedef bool            libshared_KBoolean;
#else
typedef _Bool           libshared_KBoolean;
#endif
typedef unsigned short     libshared_KChar;
typedef signed char        libshared_KByte;
typedef short              libshared_KShort;
typedef int                libshared_KInt;
typedef long long          libshared_KLong;
typedef unsigned char      libshared_KUByte;
typedef unsigned short     libshared_KUShort;
typedef unsigned int       libshared_KUInt;
typedef unsigned long long libshared_KULong;
typedef float              libshared_KFloat;
typedef double             libshared_KDouble;
typedef float __attribute__ ((__vector_size__ (16))) libshared_KVector128;
typedef void*              libshared_KNativePtr;
struct libshared_KType;
typedef struct libshared_KType libshared_KType;

typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Byte;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Short;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Int;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Long;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Float;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Double;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Char;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Boolean;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Unit;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_UByte;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_UShort;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_UInt;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_ULong;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_java_io_File;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Any;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Array;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_ByteArray;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_java_io_File_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Function0;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_java_security_MessageDigest;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_java_security_MessageDigest_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_java_security_NoSuchAlgorithmException;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlinx_coroutines_CoroutineScope;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_collections_List;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Running;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Paused;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Done;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Error;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Canceled;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_FileHarborHomePager;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Function1;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadComposePager;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_com_tencent_kuikly_core_nvi_serialization_json_JSONObject;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_com_tencent_kuikly_core_base_ViewContainer;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_com_tencent_kuikly_core_base_Color;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_com_tencent_kuikly_compose_ui_Modifier;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_Close;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_com_tencent_kuikly_core_module_SharedPreferencesModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Function2;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_collections_Map;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockParser;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockBuilder;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_HapSignatureInspector;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType_JKS;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType_PK8_PEM;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType_BKS;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Pair;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_crypto_OtpHash;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_crypto_OtpHash_SHA1;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_crypto_OtpHash_SHA256;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_crypto_OtpHash_SHA512;


typedef struct {
  /* Service functions. */
  void (*DisposeStablePointer)(libshared_KNativePtr ptr);
  void (*DisposeString)(const char* string);
  libshared_KBoolean (*IsInstance)(libshared_KNativePtr ref, const libshared_KType* type);
  libshared_kref_kotlin_Byte (*createNullableByte)(libshared_KByte);
  libshared_KByte (*getNonNullValueOfByte)(libshared_kref_kotlin_Byte);
  libshared_kref_kotlin_Short (*createNullableShort)(libshared_KShort);
  libshared_KShort (*getNonNullValueOfShort)(libshared_kref_kotlin_Short);
  libshared_kref_kotlin_Int (*createNullableInt)(libshared_KInt);
  libshared_KInt (*getNonNullValueOfInt)(libshared_kref_kotlin_Int);
  libshared_kref_kotlin_Long (*createNullableLong)(libshared_KLong);
  libshared_KLong (*getNonNullValueOfLong)(libshared_kref_kotlin_Long);
  libshared_kref_kotlin_Float (*createNullableFloat)(libshared_KFloat);
  libshared_KFloat (*getNonNullValueOfFloat)(libshared_kref_kotlin_Float);
  libshared_kref_kotlin_Double (*createNullableDouble)(libshared_KDouble);
  libshared_KDouble (*getNonNullValueOfDouble)(libshared_kref_kotlin_Double);
  libshared_kref_kotlin_Char (*createNullableChar)(libshared_KChar);
  libshared_KChar (*getNonNullValueOfChar)(libshared_kref_kotlin_Char);
  libshared_kref_kotlin_Boolean (*createNullableBoolean)(libshared_KBoolean);
  libshared_KBoolean (*getNonNullValueOfBoolean)(libshared_kref_kotlin_Boolean);
  libshared_kref_kotlin_Unit (*createNullableUnit)(void);
  libshared_kref_kotlin_UByte (*createNullableUByte)(libshared_KUByte);
  libshared_KUByte (*getNonNullValueOfUByte)(libshared_kref_kotlin_UByte);
  libshared_kref_kotlin_UShort (*createNullableUShort)(libshared_KUShort);
  libshared_KUShort (*getNonNullValueOfUShort)(libshared_kref_kotlin_UShort);
  libshared_kref_kotlin_UInt (*createNullableUInt)(libshared_KUInt);
  libshared_KUInt (*getNonNullValueOfUInt)(libshared_kref_kotlin_UInt);
  libshared_kref_kotlin_ULong (*createNullableULong)(libshared_KULong);
  libshared_KULong (*getNonNullValueOfULong)(libshared_kref_kotlin_ULong);

  /* User functions. */
  struct {
    struct {
      struct {
        struct {
          struct {
            struct {
              libshared_KType* (*_type)(void);
              libshared_kref_java_io_File_Companion (*_instance)();
              const char* (*get_pathSeparator)(libshared_kref_java_io_File_Companion thiz);
              const char* (*get_separator)(libshared_kref_java_io_File_Companion thiz);
              libshared_kref_java_io_File (*createTempFile)(libshared_kref_java_io_File_Companion thiz, const char* prefix, const char* suffix);
              libshared_kref_kotlin_ByteArray (*decodeBase64)(libshared_kref_java_io_File_Companion thiz, const char* s);
              const char* (*encodeBase64)(libshared_kref_java_io_File_Companion thiz, libshared_kref_kotlin_ByteArray data);
              void (*setModuleProvider)(libshared_kref_java_io_File_Companion thiz, libshared_kref_kotlin_Function0 provider);
            } Companion;
            libshared_KType* (*_type)(void);
            libshared_kref_java_io_File (*File)(const char* pathname);
            libshared_kref_java_io_File (*File_)(const char* parent, const char* child);
            libshared_kref_java_io_File (*File__)(libshared_kref_java_io_File parent, const char* child);
            libshared_kref_java_io_File (*get_absoluteFile)(libshared_kref_java_io_File thiz);
            const char* (*get_absolutePath)(libshared_kref_java_io_File thiz);
            const char* (*get_extension)(libshared_kref_java_io_File thiz);
            const char* (*get_name)(libshared_kref_java_io_File thiz);
            const char* (*get_parent)(libshared_kref_java_io_File thiz);
            libshared_kref_java_io_File (*get_parentFile)(libshared_kref_java_io_File thiz);
            const char* (*get_path)(libshared_kref_java_io_File thiz);
            libshared_kref_java_io_File (*copyTo)(libshared_kref_java_io_File thiz, libshared_kref_java_io_File target, libshared_KBoolean overwrite);
            libshared_KBoolean (*delete_)(libshared_kref_java_io_File thiz);
            void (*deleteOnExit)(libshared_kref_java_io_File thiz);
            libshared_KBoolean (*equals)(libshared_kref_java_io_File thiz, libshared_kref_kotlin_Any other);
            libshared_KBoolean (*exists)(libshared_kref_java_io_File thiz);
            const char* (*getAbsolutePath)(libshared_kref_java_io_File thiz);
            const char* (*getExtension)(libshared_kref_java_io_File thiz);
            const char* (*getName)(libshared_kref_java_io_File thiz);
            const char* (*getParent)(libshared_kref_java_io_File thiz);
            libshared_kref_java_io_File (*getParentFile)(libshared_kref_java_io_File thiz);
            const char* (*getPath)(libshared_kref_java_io_File thiz);
            libshared_KInt (*hashCode)(libshared_kref_java_io_File thiz);
            libshared_KBoolean (*isAbsolute)(libshared_kref_java_io_File thiz);
            libshared_KBoolean (*isDirectory)(libshared_kref_java_io_File thiz);
            libshared_KBoolean (*isFile)(libshared_kref_java_io_File thiz);
            libshared_KLong (*lastModified)(libshared_kref_java_io_File thiz);
            libshared_KLong (*length)(libshared_kref_java_io_File thiz);
            libshared_kref_kotlin_Array (*list)(libshared_kref_java_io_File thiz);
            libshared_kref_kotlin_Array (*listFiles)(libshared_kref_java_io_File thiz);
            libshared_KBoolean (*mkdir)(libshared_kref_java_io_File thiz);
            libshared_KBoolean (*mkdirs)(libshared_kref_java_io_File thiz);
            libshared_kref_kotlin_ByteArray (*readBytes)(libshared_kref_java_io_File thiz);
            const char* (*readText)(libshared_kref_java_io_File thiz);
            libshared_KBoolean (*renameTo)(libshared_kref_java_io_File thiz, libshared_kref_java_io_File dest);
            const char* (*toString)(libshared_kref_java_io_File thiz);
            void (*writeBytes)(libshared_kref_java_io_File thiz, libshared_kref_kotlin_ByteArray data);
            void (*writeText)(libshared_kref_java_io_File thiz, const char* text);
          } File;
        } io;
        struct {
          struct {
            struct {
              libshared_KType* (*_type)(void);
              libshared_kref_java_security_MessageDigest_Companion (*_instance)();
              libshared_kref_java_security_MessageDigest (*getInstance)(libshared_kref_java_security_MessageDigest_Companion thiz, const char* algorithm);
            } Companion;
            libshared_KType* (*_type)(void);
            libshared_kref_kotlin_ByteArray (*digest)(libshared_kref_java_security_MessageDigest thiz, libshared_kref_kotlin_ByteArray input);
            libshared_kref_kotlin_ByteArray (*digest_)(libshared_kref_java_security_MessageDigest thiz);
            void (*reset)(libshared_kref_java_security_MessageDigest thiz);
            void (*update)(libshared_kref_java_security_MessageDigest thiz, libshared_kref_kotlin_ByteArray input);
          } MessageDigest;
          struct {
            libshared_KType* (*_type)(void);
            libshared_kref_java_security_NoSuchAlgorithmException (*NoSuchAlgorithmException)(const char* message);
          } NoSuchAlgorithmException;
        } security;
      } java;
      struct {
        struct {
          struct {
            struct {
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine (*DownloadEngine)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform platform, libshared_kref_kotlinx_coroutines_CoroutineScope scope);
                const char* (*get_defaultDir)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine thiz);
                libshared_KBoolean (*cancel)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine thiz, const char* taskId);
                libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo (*getProgress)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine thiz, const char* taskId);
                libshared_kref_kotlin_collections_List (*listTasks)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine thiz);
                libshared_KBoolean (*pause)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine thiz, const char* taskId);
                libshared_KBoolean (*resume)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine thiz, const char* taskId);
                libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo (*start)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadEngine thiz, const char* url, const char* destDir, libshared_KInt threads);
              } DownloadEngine;
              struct {
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*get)(); /* enum entry for Running. */
                } Running;
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*get)(); /* enum entry for Paused. */
                } Paused;
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*get)(); /* enum entry for Done. */
                } Done;
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*get)(); /* enum entry for Error. */
                } Error;
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*get)(); /* enum entry for Canceled. */
                } Canceled;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Companion (*_instance)();
                  libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*fromWire)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus_Companion thiz, const char* value);
                } Companion;
                libshared_KType* (*_type)(void);
                const char* (*get_wireName)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus thiz);
              } DownloadStatus;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo (*DownloadTaskInfo)(const char* taskId, const char* url, const char* fileName, const char* destPath, libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus status, libshared_KLong total, libshared_KLong downloaded, libshared_KInt percent, libshared_KInt threadCount, libshared_KBoolean isM3u8, const char* message);
                const char* (*get_destPath)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_destPath)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, const char* set);
                libshared_KLong (*get_downloaded)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_downloaded)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, libshared_KLong set);
                const char* (*get_fileName)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_KBoolean (*get_isM3u8)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                const char* (*get_message)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_message)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, const char* set);
                libshared_KInt (*get_percent)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_percent)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, libshared_KInt set);
                libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*get_status)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_status)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus set);
                const char* (*get_taskId)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_KInt (*get_threadCount)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_threadCount)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, libshared_KInt set);
                libshared_KLong (*get_total)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_total)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, libshared_KLong set);
                const char* (*get_url)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                void (*set_url)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, const char* set);
                const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_KBoolean (*component10)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                const char* (*component11)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                const char* (*component3)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                const char* (*component4)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus (*component5)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_KLong (*component6)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_KLong (*component7)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_KInt (*component8)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_KInt (*component9)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo (*copy)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, const char* taskId, const char* url, const char* fileName, const char* destPath, libshared_kref_zhiqiu_app_fileharbor_download_DownloadStatus status, libshared_KLong total, libshared_KLong downloaded, libshared_KInt percent, libshared_KInt threadCount, libshared_KBoolean isM3u8, const char* message);
                libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz, libshared_kref_kotlin_Any other);
                libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
                const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadTaskInfo thiz);
              } DownloadTaskInfo;
              struct {
                libshared_KType* (*_type)(void);
                libshared_KBoolean (*appendBytes)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform thiz, const char* path, libshared_kref_kotlin_ByteArray data);
                libshared_KBoolean (*createOrTruncate)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform thiz, const char* path, libshared_KLong size);
                const char* (*defaultDownloadDir)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform thiz);
                void (*deleteRecursive)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform thiz, const char* path);
                libshared_KBoolean (*mkdirs)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform thiz, const char* path);
                libshared_kref_kotlin_ByteArray (*readBytes)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform thiz, const char* path);
                libshared_KBoolean (*writeAt)(libshared_kref_zhiqiu_app_fileharbor_download_DownloadPlatform thiz, const char* path, libshared_KLong offset, libshared_kref_kotlin_ByteArray data);
              } DownloadPlatform;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant (*Variant)(libshared_KInt bandwidth, const char* url, const char* resolution);
                  libshared_KInt (*get_bandwidth)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                  const char* (*get_resolution)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                  const char* (*get_url)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                  libshared_KInt (*component1)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                  const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                  const char* (*component3)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant (*copy)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz, libshared_KInt bandwidth, const char* url, const char* resolution);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Variant thiz);
                } Variant;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment (*Segment)(const char* url, libshared_KDouble durationSec, libshared_KInt sequence);
                  libshared_KDouble (*get_durationSec)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                  libshared_KInt (*get_sequence)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                  const char* (*get_url)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                  const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                  libshared_KDouble (*component2)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                  libshared_KInt (*component3)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment (*copy)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz, const char* url, libshared_KDouble durationSec, libshared_KInt sequence);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Segment thiz);
                } Segment;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo (*MediaInfo)(libshared_kref_kotlin_collections_List segments, libshared_KBoolean encrypted, libshared_KDouble totalDurationSec, libshared_KBoolean isLive);
                  libshared_KBoolean (*get_encrypted)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_KBoolean (*get_isLive)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_kref_kotlin_collections_List (*get_segments)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_KDouble (*get_totalDurationSec)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_kref_kotlin_collections_List (*component1)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_KBoolean (*component2)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_KDouble (*component3)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_KBoolean (*component4)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo (*copy)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz, libshared_kref_kotlin_collections_List segments, libshared_KBoolean encrypted, libshared_KDouble totalDurationSec, libshared_KBoolean isLive);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo thiz);
                } MediaInfo;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist (*Playlist)(libshared_KBoolean isMaster, libshared_kref_kotlin_collections_List variants, libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo media);
                  libshared_KBoolean (*get_isMaster)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo (*get_media)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                  libshared_kref_kotlin_collections_List (*get_variants)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                  libshared_KBoolean (*component1)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                  libshared_kref_kotlin_collections_List (*component2)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo (*component3)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                  libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist (*copy)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz, libshared_KBoolean isMaster, libshared_kref_kotlin_collections_List variants, libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo media);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist thiz);
                } Playlist;
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser (*_instance)();
                libshared_KBoolean (*isMasterPlaylist)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser thiz, const char* text);
                libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser_Playlist (*parse)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser thiz, const char* text, const char* baseUrl);
                const char* (*resolve)(libshared_kref_zhiqiu_app_fileharbor_download_M3u8Parser thiz, const char* baseUrl, const char* ref);
              } M3u8Parser;
            } download;
            struct {
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_ohos_FileHarborHomePager (*FileHarborHomePager)();
                libshared_kref_kotlin_Function1 (*body)(libshared_kref_zhiqiu_app_fileharbor_ohos_FileHarborHomePager thiz);
              } FileHarborHomePager;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule (*ApkAnalyzerNativeModule)();
                  void (*abcAssemble)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* paPath, const char* outPath, libshared_kref_kotlin_Function1 callback);
                  void (*abcDisasm)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* filter, libshared_kref_kotlin_Function1 callback);
                  void (*abcExport)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* outPath, libshared_kref_kotlin_Function1 callback);
                  void (*abcInfo)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, libshared_kref_kotlin_Function1 callback);
                  void (*abcMethods)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* filter, libshared_kref_kotlin_Function1 callback);
                  void (*abcPatch)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* patches, const char* outPath, libshared_kref_kotlin_Function1 callback);
                  void (*apkInfo)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, libshared_kref_kotlin_Function1 callback);
                  void (*arscText)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, libshared_kref_kotlin_Function1 callback);
                  void (*axmlText)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, libshared_kref_kotlin_Function1 callback);
                  void (*dexDisasm)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* descriptor, libshared_kref_kotlin_Function1 callback);
                  void (*dexDisasmSmali)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* descriptor, libshared_kref_kotlin_Function1 callback);
                  void (*dexInfo)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz);
                  void (*smaliAssemble)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* smaliText, const char* outPath, libshared_kref_kotlin_Function1 callback);
                } ApkAnalyzerNativeModule;
              } apkanalyzer;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule (*ArchiveNativeModule)();
                  void (*compressFiles)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* pathsJson, const char* outZipPath, libshared_KInt level, libshared_kref_kotlin_Function1 callback);
                  void (*compressStreamFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* srcPath, const char* outPath, const char* format, libshared_kref_kotlin_Function1 callback);
                  void (*compressTar)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* pathsJson, const char* outTarPath, libshared_kref_kotlin_Function1 callback);
                  void (*compressZip)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* srcPath, const char* outZipPath, libshared_KInt level, libshared_kref_kotlin_Function1 callback);
                  void (*decompressStreamFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* srcPath, const char* outPath, const char* format, libshared_kref_kotlin_Function1 callback);
                  void (*extractTar)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* tarPath, const char* outDir, libshared_kref_kotlin_Function1 callback);
                  void (*extractZip)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* zipPath, const char* outDir, libshared_kref_kotlin_Function1 callback);
                  void (*gunzipFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* gzPath, const char* outPath, libshared_kref_kotlin_Function1 callback);
                  void (*gzipFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* srcPath, const char* outGzPath, libshared_kref_kotlin_Function1 callback);
                  void (*listEntries)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* zipPath, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz);
                } ArchiveNativeModule;
              } archive;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule (*CryptoNativeModule)();
                  void (*aesGcmDecrypt)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz, const char* keyBase64, const char* ivBase64, const char* cipherBase64, libshared_kref_kotlin_Function1 callback);
                  void (*aesGcmEncrypt)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz, const char* keyBase64, const char* ivBase64, const char* plainBase64, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz);
                  void (*randomBytes)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz, libshared_KInt size, libshared_kref_kotlin_Function1 callback);
                  void (*sha256)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz, const char* dataBase64, libshared_kref_kotlin_Function1 callback);
                } CryptoNativeModule;
              } crypto;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule (*DatabaseNativeModule)();
                  void (*close)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* dbName, libshared_kref_kotlin_Function1 callback);
                  void (*execute)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* dbName, const char* sql, const char* argsJson, libshared_kref_kotlin_Function1 callback);
                  void (*executeBatch)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* dbName, const char* sqlsJson, libshared_kref_kotlin_Function1 callback);
                  void (*exportFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* dbName, const char* destPath, libshared_kref_kotlin_Function1 callback);
                  void (*importFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* sourcePath, const char* dbName, libshared_kref_kotlin_Function1 callback);
                  void (*listTables)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* dbName, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz);
                  void (*open)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* dbName, libshared_kref_kotlin_Function1 callback);
                  void (*query)(libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule thiz, const char* dbName, const char* sql, const char* argsJson, libshared_kref_kotlin_Function1 callback);
                } DatabaseNativeModule;
              } database;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo (*DownloadTaskInfo)(const char* taskId, const char* url, const char* fileName, const char* destPath, const char* status, libshared_KLong total, libshared_KLong downloaded, libshared_KInt percent, libshared_KInt threadCount, libshared_KBoolean isM3u8, const char* message);
                  const char* (*get_destPath)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KLong (*get_downloaded)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*get_fileName)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KBoolean (*get_isM3u8)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*get_message)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KInt (*get_percent)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*get_status)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*get_taskId)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KInt (*get_threadCount)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KLong (*get_total)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*get_url)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KBoolean (*component10)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*component11)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*component3)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*component4)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*component5)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KLong (*component6)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KLong (*component7)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KInt (*component8)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_KInt (*component9)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz, const char* taskId, const char* url, const char* fileName, const char* destPath, const char* status, libshared_KLong total, libshared_KLong downloaded, libshared_KInt percent, libshared_KInt threadCount, libshared_KBoolean isM3u8, const char* message);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo thiz);
                } DownloadTaskInfo;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadComposePager (*DownloadComposePager)();
                  void (*willInit)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadComposePager thiz);
                } DownloadComposePager;
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule (*DownloadNativeModule)();
                  const char* (*cancel)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz, const char* taskId);
                  const char* (*getDefaultDir)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz);
                  const char* (*getProgress)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz, const char* taskId);
                  const char* (*listTasks)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz);
                  const char* (*pause)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz, const char* taskId);
                  const char* (*resume)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz, const char* taskId);
                  void (*start)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule thiz, const char* url, const char* destDir, libshared_KInt threads, libshared_kref_kotlin_Function1 callback);
                } DownloadNativeModule;
              } download;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry (*FileEntry)(const char* name, const char* path, libshared_KBoolean isDir, libshared_KLong size, libshared_KLong modified);
                  libshared_KBoolean (*get_isDir)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*get_modified)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*get_name)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*get_path)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*get_size)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KBoolean (*component3)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*component4)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*component5)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz, const char* name, const char* path, libshared_KBoolean isDir, libshared_KLong size, libshared_KLong modified);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                } FileEntry;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager (*FileManagerComposePager)();
                  void (*willInit)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager thiz);
                } FileManagerComposePager;
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule (*FileManagerNativeModule)();
                  void (*createDirectory)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* parent, const char* name, libshared_kref_kotlin_Function1 callback);
                  void (*delete_)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_kref_kotlin_Function1 callback);
                  void (*getRoots)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*listDirectory)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz);
                  void (*pickDirectory)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  const char* (*readChunk)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_KLong offset, libshared_KInt length);
                  void (*readText)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_kref_kotlin_Function1 callback);
                  void (*rename)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, const char* newName, libshared_kref_kotlin_Function1 callback);
                  const char* (*syncFileOp)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, libshared_kref_com_tencent_kuikly_core_nvi_serialization_json_JSONObject args);
                  void (*writeText)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, const char* text, libshared_kref_kotlin_Function1 callback);
                } FileManagerNativeModule;
              } filemanager;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule (*FtpClientNativeModule)();
                  void (*close)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*connect)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* host, libshared_KInt port, const char* user, const char* password, libshared_KBoolean secure, libshared_kref_kotlin_Function1 callback);
                  void (*downloadTo)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* localPath, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  void (*list)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  void (*mkdir)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz);
                  void (*pwd)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*remove)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  void (*removeEmptyDir)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  void (*rename)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* sourcePath, const char* targetPath, libshared_kref_kotlin_Function1 callback);
                  void (*uploadFrom)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule thiz, const char* localPath, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                } FtpClientNativeModule;
              } ftpclient;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule (*FtpServerNativeModule)();
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule thiz);
                  void (*start)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule thiz, libshared_KInt port, libshared_KInt pasvMin, libshared_KInt pasvMax, const char* rootDir, libshared_kref_kotlin_Function1 callback);
                  void (*status)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*stop)(libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                } FtpServerNativeModule;
              } ftpserver;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule (*HttpNativeModule)();
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule thiz);
                  void (*request)(libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule thiz, const char* method, const char* url, const char* headersJson, const char* bodyBase64, libshared_KInt timeoutMs, libshared_kref_kotlin_Function1 callback);
                } HttpNativeModule;
              } http;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule (*HttpServerNativeModule)();
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule thiz);
                  void (*start)(libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule thiz, libshared_KInt port, const char* rootDir, libshared_kref_kotlin_Function1 callback);
                  void (*status)(libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*stop)(libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                } HttpServerNativeModule;
              } httpserver;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo (*MoveTo)(libshared_KFloat x, libshared_KFloat y);
                    libshared_KFloat (*get_x)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz);
                    libshared_KFloat (*get_y)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz);
                    libshared_KFloat (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz);
                    libshared_KFloat (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz, libshared_KFloat x, libshared_KFloat y);
                    libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz, libshared_kref_kotlin_Any other);
                    libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz);
                    const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo thiz);
                  } MoveTo;
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo (*LineTo)(libshared_KFloat x, libshared_KFloat y);
                    libshared_KFloat (*get_x)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz);
                    libshared_KFloat (*get_y)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz);
                    libshared_KFloat (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz);
                    libshared_KFloat (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz, libshared_KFloat x, libshared_KFloat y);
                    libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz, libshared_kref_kotlin_Any other);
                    libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz);
                    const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo thiz);
                  } LineTo;
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo (*QuadTo)(libshared_KFloat x1, libshared_KFloat y1, libshared_KFloat x2, libshared_KFloat y2);
                    libshared_KFloat (*get_x1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_KFloat (*get_x2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_KFloat (*get_y1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_KFloat (*get_y2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_KFloat (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_KFloat (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_KFloat (*component3)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_KFloat (*component4)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz, libshared_KFloat x1, libshared_KFloat y1, libshared_KFloat x2, libshared_KFloat y2);
                    libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz, libshared_kref_kotlin_Any other);
                    libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                    const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo thiz);
                  } QuadTo;
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo (*CubicTo)(libshared_KFloat x1, libshared_KFloat y1, libshared_KFloat x2, libshared_KFloat y2, libshared_KFloat x3, libshared_KFloat y3);
                    libshared_KFloat (*get_x1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*get_x2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*get_x3)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*get_y1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*get_y2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*get_y3)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*component3)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*component4)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*component5)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_KFloat (*component6)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz, libshared_KFloat x1, libshared_KFloat y1, libshared_KFloat x2, libshared_KFloat y2, libshared_KFloat x3, libshared_KFloat y3);
                    libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz, libshared_kref_kotlin_Any other);
                    libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                    const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo thiz);
                  } CubicTo;
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp_Close (*_instance)();
                  } Close;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_PathOp (*PathOp)();
                } PathOp;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs (*_instance)();
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Android)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Apps)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Archive)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Bookmark)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Check)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_ChevronLeft)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_ChevronRight)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Close)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Download)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Edit)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_File)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Folder)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Image)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Lock)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Menu)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_More)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_MusicNote)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Play)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Plus)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Search)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Settings)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Share)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*get_Trash)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*forFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs thiz, const char* name, libshared_KBoolean isDir);
                } VectorGlyphs;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*VectorGlyph)(libshared_kref_kotlin_collections_List paths, libshared_KFloat viewport, libshared_KBoolean fill, libshared_KFloat strokeWidth);
                  libshared_KBoolean (*get_fill)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_kref_kotlin_collections_List (*get_paths)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_KFloat (*get_strokeWidth)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_KFloat (*get_viewport)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_kref_kotlin_collections_List (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_KFloat (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_KBoolean (*component3)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_KFloat (*component4)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz, libshared_kref_kotlin_collections_List paths, libshared_KFloat viewport, libshared_KBoolean fill, libshared_KFloat strokeWidth);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph thiz);
                } VectorGlyph;
                void (*dslVectorIcon)(libshared_kref_com_tencent_kuikly_core_base_ViewContainer thiz, libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph glyph, libshared_kref_com_tencent_kuikly_core_base_Color color, libshared_KFloat size);
                libshared_kref_kotlin_collections_List (*parseSvgPath)(const char* d, libshared_KFloat scale);
                void (*VectorIcon)(libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph glyph, libshared_KULong tint, libshared_kref_com_tencent_kuikly_compose_ui_Modifier modifier);
              } icons;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule_Companion thiz);
                    const char* (*get_MULTICAST_ADDRESS)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule_Companion thiz);
                    const char* (*get_PROTOCOL_VERSION)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule_Companion thiz);
                    libshared_KInt (*get_UDP_PORT)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule (*LanDiscoveryNativeModule)();
                  void (*getDevices)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule thiz);
                  void (*setLocalInfo)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule thiz, const char* deviceId, const char* alias, libshared_KInt port, const char* deviceType, const char* protocol, libshared_kref_kotlin_Function1 callback);
                  void (*start)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*status)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*stop)(libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                } LanDiscoveryNativeModule;
              } lan;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule (*MediaNativeModule)();
                  void (*audioPause)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*audioPlay)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, const char* filePath, libshared_kref_kotlin_Function1 callback);
                  void (*audioRecordStart)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, const char* outPath, libshared_kref_kotlin_Function1 callback);
                  void (*audioRecordStop)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*audioSeek)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, libshared_KInt positionMs, libshared_kref_kotlin_Function1 callback);
                  void (*audioStatus)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*audioStop)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*imageInfo)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, const char* filePath, libshared_kref_kotlin_Function1 callback);
                  void (*imageThumbnail)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz, const char* filePath, const char* outPath, libshared_KInt maxSide, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule thiz);
                } MediaNativeModule;
              } media;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule (*ScanNativeModule)();
                  void (*generateBarcode)(libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule thiz, const char* content, const char* outPath, libshared_KInt width, libshared_KInt height, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule thiz);
                  void (*startScan)(libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                } ScanNativeModule;
              } scan;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge (*_instance)();
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*active)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz);
                  void (*addListener)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, libshared_kref_kotlin_Function0 listener);
                  void (*attach)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, libshared_kref_com_tencent_kuikly_core_module_SharedPreferencesModule prefs, libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule native);
                  const char* (*exportMetadataJson)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz);
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*find)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* id);
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails (*inspectHap)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* path);
                  libshared_kref_kotlin_collections_List (*list)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz);
                  void (*load)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz);
                  void (*pickAndImportJks)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* name, const char* alias, const char* storePassword, const char* keyPassword, libshared_kref_kotlin_Function2 onResult);
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*remove)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* id);
                  void (*removeListener)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, libshared_kref_kotlin_Function0 listener);
                  void (*select)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* id);
                  void (*signHap)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* inputPath, const char* outputPath, libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey key, libshared_kref_kotlin_Function2 onResult);
                  void (*unlock)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* id, const char* storePassword, const char* keyPassword, libshared_kref_kotlin_Function2 onResult);
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*update)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* id, libshared_kref_kotlin_Function1 transform);
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*upsert)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey key);
                } SignatureBridge;
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule (*SignatureNativeModule)();
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz);
                  void (*pickJksFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  const char* (*readFileBase64)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, const char* path);
                  void (*signHap)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, const char* inputPath, const char* outputPath, const char* keyJson, libshared_kref_kotlin_Function1 callback);
                  void (*verifyJks)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, const char* filePath, const char* alias, const char* storePassword, const char* keyPassword, libshared_kref_kotlin_Function1 callback);
                } SignatureNativeModule;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase (*SignaturePagerBase)();
                  void (*closePager)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase thiz);
                  libshared_kref_kotlin_collections_Map (*createExternalModules)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase thiz);
                  void (*created)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase thiz);
                } SignaturePagerBase;
              } signature;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager (*TextEditorComposePager)();
                  void (*willInit)(libshared_kref_zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager thiz);
                } TextEditorComposePager;
              } texteditor;
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule_Companion (*_instance)();
                    const char* (*get_MODULE_NAME)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule_Companion thiz);
                  } Companion;
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule (*WebDavClientNativeModule)();
                  void (*close)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*connect)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* url, const char* username, const char* password, libshared_KInt authType, libshared_kref_kotlin_Function1 callback);
                  void (*cp)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* sourcePath, const char* targetPath, libshared_kref_kotlin_Function1 callback);
                  void (*delete_)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  void (*list)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  void (*mkdir)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* remotePath, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz);
                  void (*mv)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* sourcePath, const char* targetPath, libshared_kref_kotlin_Function1 callback);
                  void (*put)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* remotePath, const char* localPath, libshared_kref_kotlin_Function1 callback);
                  void (*writeTo)(libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule thiz, const char* remotePath, const char* localPath, libshared_kref_kotlin_Function1 callback);
                } WebDavClientNativeModule;
              } webdav;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge (*_instance)();
                libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule (*apkAnalyzer)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule (*archive)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule (*crypto)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule (*database)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule (*download)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule (*fileManager)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule (*ftpClient)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule (*ftpServer)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_http_HttpNativeModule (*http)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule (*httpServer)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                void (*install)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz, libshared_kref_kotlin_Function1 moduleProvider);
                libshared_kref_zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule (*lanDiscovery)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_media_MediaNativeModule (*media)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule (*scan)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule (*signature)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
                libshared_kref_zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule (*webDavClient)(libshared_kref_zhiqiu_app_fileharbor_ohos_OhosBridge thiz);
              } OhosBridge;
            } ohos;
            struct {
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds (*_instance)();
                libshared_KInt (*get_CODE_SIGN)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
                libshared_KInt (*get_ENTERPRISE_CODE_RE_SIGN)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
                libshared_KInt (*get_ENTERPRISE_RE_SIGN)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
                libshared_KInt (*get_PERMISSION_SIGN)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
                libshared_KInt (*get_PROFILE)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
                libshared_KInt (*get_PROOF_OF_ROTATION)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
                libshared_KInt (*get_PROPERTY)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
                libshared_KInt (*get_SIGNATURE_SCHEME_V1)(libshared_kref_zhiqiu_app_fileharbor_signature_HapBlockIds thiz);
              } HapBlockIds;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout (*HapZipLayout)(libshared_KInt cdOffset, libshared_KInt cdSize, libshared_KInt eocdOffset);
                libshared_KInt (*get_cdOffset)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
                libshared_KInt (*get_cdSize)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
                libshared_KInt (*get_eocdOffset)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
                libshared_KInt (*component1)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
                libshared_KInt (*component2)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
                libshared_KInt (*component3)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout (*copy)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz, libshared_KInt cdOffset, libshared_KInt cdSize, libshared_KInt eocdOffset);
                libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz, libshared_kref_kotlin_Any other);
                libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
                const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout thiz);
              } HapZipLayout;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock (*HapSignBlock)(libshared_KInt version, libshared_KInt blockCount, libshared_kref_kotlin_collections_Map blocks, libshared_KInt startOffset, libshared_KInt totalSize, libshared_KInt cdOffset);
                libshared_KInt (*get_blockCount)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_kref_kotlin_collections_Map (*get_blocks)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*get_cdOffset)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                const char* (*get_schemeLabel)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*get_startOffset)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*get_totalSize)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*get_version)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*component1)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*component2)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_kref_kotlin_collections_Map (*component3)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*component4)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*component5)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_KInt (*component6)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock (*copy)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz, libshared_KInt version, libshared_KInt blockCount, libshared_kref_kotlin_collections_Map blocks, libshared_KInt startOffset, libshared_KInt totalSize, libshared_KInt cdOffset);
                libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz, libshared_kref_kotlin_Any other);
                libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
                const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock thiz);
              } HapSignBlock;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockParser (*_instance)();
                libshared_kref_kotlin_Int (*findEocd)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockParser thiz, libshared_kref_kotlin_ByteArray data);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlock (*parse)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockParser thiz, libshared_kref_kotlin_ByteArray data);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapZipLayout (*readZipLayout)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockParser thiz, libshared_kref_kotlin_ByteArray data);
              } HapSignBlockParser;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockBuilder (*_instance)();
                libshared_kref_kotlin_ByteArray (*build)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockBuilder thiz, libshared_kref_kotlin_collections_List blocks, libshared_KInt version);
                libshared_kref_kotlin_ByteArray (*computeContentDigest)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockBuilder thiz, libshared_kref_kotlin_collections_List segments, libshared_kref_kotlin_collections_List optionalBlockValues);
                libshared_kref_kotlin_ByteArray (*encodeDigestPairs)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockBuilder thiz, libshared_kref_kotlin_collections_List pairs);
                libshared_kref_kotlin_ByteArray (*updateEocdCdOffset)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignBlockBuilder thiz, libshared_kref_kotlin_ByteArray zipTail, libshared_KInt newCdOffset);
              } HapSignBlockBuilder;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_HapSignatureInspector (*_instance)();
                const char* (*certFingerprints)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignatureInspector thiz, libshared_kref_kotlin_ByteArray data);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails (*inspect)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignatureInspector thiz, libshared_kref_kotlin_ByteArray data);
                libshared_KBoolean (*isSigned)(libshared_kref_zhiqiu_app_fileharbor_signature_HapSignatureInspector thiz, libshared_kref_kotlin_ByteArray data);
              } HapSignatureInspector;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson (*_instance)();
                libshared_kref_kotlin_collections_List (*asList)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson thiz, libshared_kref_kotlin_Any value);
                libshared_kref_kotlin_collections_Map (*asMap)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson thiz, libshared_kref_kotlin_Any value);
                const char* (*asString)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson thiz, libshared_kref_kotlin_Any value);
                const char* (*encode)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson thiz, libshared_kref_kotlin_Any value);
                libshared_kref_kotlin_Any (*parse)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson thiz, const char* text);
                libshared_kref_kotlin_collections_Map (*parseObject)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureJson thiz, const char* text);
              } SignatureJson;
              struct {
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType (*get)(); /* enum entry for JKS. */
                } JKS;
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType (*get)(); /* enum entry for PK8_PEM. */
                } PK8_PEM;
                struct {
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType (*get)(); /* enum entry for BKS. */
                } BKS;
                libshared_KType* (*_type)(void);
              } SignatureKeyType;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*SignatureKey)(const char* id, const char* name, const char* filePath, const char* alias, const char* storePassword, const char* keyPassword, libshared_KBoolean isDebug, libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType type, const char* certificatePath, libshared_KBoolean locked);
                const char* (*get_alias)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*get_certificatePath)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*get_filePath)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*get_id)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                libshared_KBoolean (*get_isDebug)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*get_keyPassword)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                libshared_KBoolean (*get_locked)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*get_name)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*get_storePassword)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType (*get_type)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                libshared_KBoolean (*component10)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*component3)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*component4)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*component5)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*component6)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                libshared_KBoolean (*component7)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType (*component8)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*component9)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*copy)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz, const char* id, const char* name, const char* filePath, const char* alias, const char* storePassword, const char* keyPassword, libshared_KBoolean isDebug, libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKeyType type, const char* certificatePath, libshared_KBoolean locked);
                libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz, libshared_kref_kotlin_Any other);
                libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
                const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey thiz);
              } SignatureKey;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate (*SignatureCertificate)(const char* subjectDn, const char* issuerDn, const char* sha256Fingerprint, const char* notBefore, const char* notAfter);
                const char* (*get_issuerDn)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*get_notAfter)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*get_notBefore)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*get_sha256Fingerprint)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*get_subjectDn)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*component3)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*component4)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*component5)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate (*copy)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz, const char* subjectDn, const char* issuerDn, const char* sha256Fingerprint, const char* notBefore, const char* notAfter);
                libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz, libshared_kref_kotlin_Any other);
                libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
                const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureCertificate thiz);
              } SignatureCertificate;
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails (*SignatureDetails)(libshared_kref_kotlin_collections_List schemes, libshared_kref_kotlin_collections_List certificates, const char* profileType, const char* bundleName, libshared_KBoolean digestVerified);
                const char* (*get_bundleName)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_kref_kotlin_collections_List (*get_certificates)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_KBoolean (*get_digestVerified)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_KBoolean (*get_isSigned)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                const char* (*get_profileType)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                const char* (*get_schemeLabel)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_kref_kotlin_collections_List (*get_schemes)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_kref_kotlin_collections_List (*component1)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_kref_kotlin_collections_List (*component2)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                const char* (*component3)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                const char* (*component4)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_KBoolean (*component5)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails (*copy)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz, libshared_kref_kotlin_collections_List schemes, libshared_kref_kotlin_collections_List certificates, const char* profileType, const char* bundleName, libshared_KBoolean digestVerified);
                libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz, libshared_kref_kotlin_Any other);
                libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
                const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureDetails thiz);
              } SignatureDetails;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager_Companion (*_instance)();
                  const char* (*get_KEY_ACTIVE_KEYSTORE)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager_Companion thiz);
                  const char* (*get_KEY_KEYSTORES)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager_Companion thiz);
                } Companion;
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager (*SignatureManager)();
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*active)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz);
                void (*addListener)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, libshared_kref_kotlin_Function0 listener);
                const char* (*currentActiveId)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz);
                const char* (*currentKeysJson)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz);
                const char* (*exportMetadataJson)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*find)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, const char* id);
                libshared_kref_kotlin_collections_List (*list)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz);
                void (*load)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, const char* keysJson, const char* activeId);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*remove)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, const char* id);
                void (*removeListener)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, libshared_kref_kotlin_Function0 listener);
                void (*select)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, const char* id);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*unlock)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, const char* id, const char* storePassword, const char* keyPassword);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*update)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, const char* id, libshared_kref_kotlin_Function1 transform);
                libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*upsert)(libshared_kref_zhiqiu_app_fileharbor_signature_SignatureManager thiz, libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey key);
              } SignatureManager;
            } signature;
          } fileharbor;
        } app;
        struct {
          struct {
            struct {
              libshared_kref_zhiqiu_crypto_OtpHash (*get)(); /* enum entry for SHA1. */
            } SHA1;
            struct {
              libshared_kref_zhiqiu_crypto_OtpHash (*get)(); /* enum entry for SHA256. */
            } SHA256;
            struct {
              libshared_kref_zhiqiu_crypto_OtpHash (*get)(); /* enum entry for SHA512. */
            } SHA512;
            libshared_KType* (*_type)(void);
          } OtpHash;
          libshared_kref_kotlin_ByteArray (*aesCbcDecrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray ciphertext);
          libshared_kref_kotlin_ByteArray (*aesCbcDecryptRaw)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*aesCbcEncrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray plaintext);
          libshared_kref_kotlin_ByteArray (*aesCbcEncryptRaw)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*aesCtr)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*aesCtr_)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, const char* data);
          libshared_kref_kotlin_ByteArray (*aesGcmDecrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray ciphertext, libshared_kref_kotlin_ByteArray tag, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_ByteArray (*aesGcmDecryptOrNull)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray ciphertext, libshared_kref_kotlin_ByteArray tag, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_Pair (*aesGcmEncrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray plaintext, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_Pair (*aesGcmEncrypt_)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, const char* plaintext, const char* aad);
          libshared_kref_kotlin_ByteArray (*aesCmac)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray message);
          libshared_kref_kotlin_ByteArray (*aesCmac_)(libshared_kref_kotlin_ByteArray key, const char* message);
          libshared_kref_kotlin_ByteArray (*aes256GcmDecrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray ciphertext, libshared_kref_kotlin_ByteArray tag, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_ByteArray (*aes256GcmDecryptOrNull)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray ciphertext, libshared_kref_kotlin_ByteArray tag, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_Pair (*aes256GcmEncrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray plaintext, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_Pair (*aes256GcmEncrypt_)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, const char* plaintext, const char* aad);
          libshared_kref_kotlin_ByteArray (*argon2id)(libshared_kref_kotlin_ByteArray password, libshared_kref_kotlin_ByteArray salt, libshared_KInt t, libshared_KInt m, libshared_KInt p, libshared_KInt tagLen, libshared_kref_kotlin_ByteArray secret, libshared_kref_kotlin_ByteArray ad);
          libshared_kref_kotlin_ByteArray (*argon2id_)(const char* password, libshared_kref_kotlin_ByteArray salt, libshared_KInt t, libshared_KInt m, libshared_KInt p, libshared_KInt tagLen, libshared_kref_kotlin_ByteArray secret, libshared_kref_kotlin_ByteArray ad);
          libshared_kref_kotlin_ByteArray (*fromBase64)(const char* thiz);
          const char* (*toBase64)(libshared_kref_kotlin_ByteArray thiz);
          libshared_kref_kotlin_ByteArray (*blake2b)(libshared_kref_kotlin_ByteArray message, libshared_KInt digestLen);
          libshared_kref_kotlin_ByteArray (*blake2b_)(const char* thiz, libshared_KInt digestLen);
          const char* (*blake2bHex)(const char* thiz, libshared_KInt digestLen);
          libshared_kref_kotlin_ByteArray (*aes256CbcDecrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray ciphertext);
          libshared_kref_kotlin_ByteArray (*aes256CbcDecryptRaw)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*aes256CbcEncrypt)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray plaintext);
          libshared_kref_kotlin_ByteArray (*aes256CbcEncryptRaw)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*pkcs7Pad)(libshared_kref_kotlin_ByteArray data, libshared_KInt blockSize);
          libshared_kref_kotlin_ByteArray (*pkcs7Unpad)(libshared_kref_kotlin_ByteArray data, libshared_KInt blockSize);
          libshared_kref_kotlin_ByteArray (*chacha20)(libshared_kref_kotlin_ByteArray key, libshared_KInt counter, libshared_kref_kotlin_ByteArray nonce, libshared_kref_kotlin_ByteArray plaintext);
          libshared_kref_kotlin_ByteArray (*chacha20_)(libshared_kref_kotlin_ByteArray key, libshared_KInt counter, libshared_kref_kotlin_ByteArray nonce, const char* plaintext);
          libshared_kref_kotlin_ByteArray (*chacha20Block)(libshared_kref_kotlin_ByteArray key, libshared_KInt counter, libshared_kref_kotlin_ByteArray nonce);
          libshared_kref_kotlin_ByteArray (*chacha20Poly1305Open)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray nonce, libshared_kref_kotlin_ByteArray ciphertextAndTag, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_ByteArray (*chacha20Poly1305Seal)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray nonce, libshared_kref_kotlin_ByteArray plaintext, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_ByteArray (*chacha20Poly1305Seal_)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray nonce, const char* plaintext, const char* aad);
          libshared_kref_kotlin_ByteArray (*poly1305Mac)(libshared_kref_kotlin_ByteArray message, libshared_kref_kotlin_ByteArray key);
          libshared_kref_kotlin_ByteArray (*aes256Ctr)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*aes256Ctr_)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray iv, const char* data);
          libshared_KBoolean (*constantTimeEquals)(libshared_kref_kotlin_ByteArray a, libshared_kref_kotlin_ByteArray b);
          libshared_kref_kotlin_ByteArray (*hmacSha256)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*pbkdf2HmacSha256)(libshared_kref_kotlin_ByteArray password, libshared_kref_kotlin_ByteArray salt, libshared_KInt iterations, libshared_KInt keyLen);
          libshared_kref_kotlin_ByteArray (*randomBytes)(libshared_KInt n);
          libshared_kref_kotlin_ByteArray (*sha256)(libshared_kref_kotlin_ByteArray message);
          libshared_kref_kotlin_ByteArray (*fromHex)(const char* thiz);
          libshared_kref_kotlin_ByteArray (*hmacSha256_)(const char* thiz, libshared_kref_kotlin_ByteArray key);
          libshared_kref_kotlin_ByteArray (*sha256_)(const char* thiz);
          const char* (*sha256Hex)(const char* thiz);
          const char* (*toHex)(libshared_kref_kotlin_ByteArray thiz);
          libshared_kref_kotlin_ByteArray (*hmacSha512)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*sha512)(libshared_kref_kotlin_ByteArray message);
          libshared_kref_kotlin_ByteArray (*hmacSha512_)(const char* thiz, libshared_kref_kotlin_ByteArray key);
          libshared_kref_kotlin_ByteArray (*sha512_)(const char* thiz);
          const char* (*sha512Hex)(const char* thiz);
          libshared_kref_kotlin_ByteArray (*ed25519PublicKeyFromSeed)(libshared_kref_kotlin_ByteArray seed);
          libshared_kref_kotlin_ByteArray (*ed25519Sign)(libshared_kref_kotlin_ByteArray seed, libshared_kref_kotlin_ByteArray message);
          libshared_KBoolean (*ed25519Verify)(libshared_kref_kotlin_ByteArray publicKey, libshared_kref_kotlin_ByteArray message, libshared_kref_kotlin_ByteArray signature);
          libshared_kref_kotlin_ByteArray (*ed25519PemToPkcs8Der)(const char* pem);
          libshared_kref_kotlin_ByteArray (*ed25519PemToPublicKey)(const char* pem);
          libshared_kref_kotlin_ByteArray (*ed25519PemToSeed)(const char* pem);
          libshared_kref_kotlin_ByteArray (*ed25519PemToSpkiDer)(const char* pem);
          const char* (*ed25519Pkcs8DerToPem)(libshared_kref_kotlin_ByteArray der);
          libshared_kref_kotlin_ByteArray (*ed25519Pkcs8DerToSeed)(libshared_kref_kotlin_ByteArray der);
          const char* (*ed25519PrivateKeyToPem)(libshared_kref_kotlin_ByteArray seed);
          libshared_kref_kotlin_ByteArray (*ed25519PrivateKeyToPkcs8Der)(libshared_kref_kotlin_ByteArray seed);
          const char* (*ed25519PublicKeyToPem)(libshared_kref_kotlin_ByteArray publicKey);
          libshared_kref_kotlin_ByteArray (*ed25519PublicKeyToSpkiDer)(libshared_kref_kotlin_ByteArray publicKey);
          const char* (*ed25519SpkiDerToPem)(libshared_kref_kotlin_ByteArray der);
          libshared_kref_kotlin_ByteArray (*ed25519SpkiDerToPublicKey)(libshared_kref_kotlin_ByteArray der);
          libshared_kref_kotlin_ByteArray (*hkdfSha256)(libshared_kref_kotlin_ByteArray ikm, libshared_kref_kotlin_ByteArray salt, libshared_kref_kotlin_ByteArray info, libshared_KInt keyLen);
          libshared_kref_kotlin_ByteArray (*hkdfSha512)(libshared_kref_kotlin_ByteArray ikm, libshared_kref_kotlin_ByteArray salt, libshared_kref_kotlin_ByteArray info, libshared_KInt keyLen);
          libshared_kref_kotlin_ByteArray (*pbkdf2HmacSha1)(libshared_kref_kotlin_ByteArray password, libshared_kref_kotlin_ByteArray salt, libshared_KInt iterations, libshared_KInt keyLen);
          libshared_kref_kotlin_ByteArray (*pbkdf2HmacSha512)(libshared_kref_kotlin_ByteArray password, libshared_kref_kotlin_ByteArray salt, libshared_KInt iterations, libshared_KInt keyLen);
          libshared_KInt (*hotp)(libshared_kref_kotlin_ByteArray key, libshared_KLong counter, libshared_KInt digits);
          libshared_KInt (*totp)(libshared_kref_kotlin_ByteArray key, libshared_KLong timestampMillis, libshared_KInt periodSeconds, libshared_KInt digits, libshared_kref_zhiqiu_crypto_OtpHash hash);
          const char* (*otpString)(libshared_KInt thiz, libshared_KInt digits);
          libshared_kref_kotlin_ByteArray (*hmacSha1)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray data);
          libshared_kref_kotlin_ByteArray (*sha1)(libshared_kref_kotlin_ByteArray message);
          const char* (*sha1Hex)(const char* thiz);
          libshared_kref_kotlin_ByteArray (*sha3_256)(libshared_kref_kotlin_ByteArray message);
          libshared_kref_kotlin_ByteArray (*sha3_512)(libshared_kref_kotlin_ByteArray message);
          libshared_kref_kotlin_ByteArray (*shake128)(libshared_kref_kotlin_ByteArray message, libshared_KInt outputLen);
          libshared_kref_kotlin_ByteArray (*shake256)(libshared_kref_kotlin_ByteArray message, libshared_KInt outputLen);
          const char* (*sha3_256Hex)(const char* thiz);
          const char* (*sha3_512Hex)(const char* thiz);
          libshared_kref_kotlin_ByteArray (*hChaCha20)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray nonce);
          libshared_kref_kotlin_ByteArray (*xchacha20)(libshared_kref_kotlin_ByteArray key, libshared_KInt counter, libshared_kref_kotlin_ByteArray nonce, libshared_kref_kotlin_ByteArray plaintext);
          libshared_kref_kotlin_ByteArray (*xchacha20Poly1305Open)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray nonce, libshared_kref_kotlin_ByteArray ciphertextAndTag, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_ByteArray (*xchacha20Poly1305Seal)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray nonce, libshared_kref_kotlin_ByteArray plaintext, libshared_kref_kotlin_ByteArray aad);
          libshared_kref_kotlin_ByteArray (*xchacha20Poly1305Seal_)(libshared_kref_kotlin_ByteArray key, libshared_kref_kotlin_ByteArray nonce, const char* plaintext, const char* aad);
        } crypto;
      } zhiqiu;
      libshared_KInt (*initKuikly)();
    } root;
  } kotlin;
} libshared_ExportedSymbols;
extern libshared_ExportedSymbols* libshared_symbols(void);
#ifdef __cplusplus
}  /* extern "C" */
#endif
#endif  /* KONAN_LIBSHARED_H */
