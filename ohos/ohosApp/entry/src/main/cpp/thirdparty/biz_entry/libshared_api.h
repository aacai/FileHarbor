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
} libshared_kref_org_jetbrains_compose_resources_StringResource;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_fileharbor_shared_generated_resources_Res;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_fileharbor_shared_generated_resources_Res_string;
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
} libshared_kref_org_jetbrains_compose_resources_StringResource_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortField;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortField_NAME;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortField_SIZE;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortField_LAST_MODIFIED;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder_ASCENDING;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder_DESCENDING;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig;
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
} libshared_kref_kotlin_collections_Map;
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
} libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_androidx_compose_runtime_ProvidableCompositionLocal;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent_Pink;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent_Orange;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent_Amber;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent_Blue;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent_Violet;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Kotlin;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Java;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Python;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_JavaScript;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_TypeScript;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_ArkTS;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_JSON;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_XML;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_HTML;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_CSS;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_C;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_CPlus;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Go;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Rust;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Swift;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Shell;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Batch;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_PowerShell;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_SQL;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Markdown;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Log;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Ini;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Toml;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Yaml;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Smali;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_PlainText;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_EditorLanguage_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_collections_Set;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_text_Regex;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules_Companion;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_HighlightState;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_SyntaxHighlighter;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Pair;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_Token;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Keyword;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_String;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Comment;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Number;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Type;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Function;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Parameter;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Operator;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Punctuation;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Plain;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Annotation;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_highlight_TokenType_Error;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_render_EditorTheme;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_zhiqiu_codeeditor_render_EditorTheme_Companion;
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
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_fileharbor_shared_generated_resources_Res_string (*_instance)();
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_app)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_copyright)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_opensource_licenses)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_opensource_licenses_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_ai)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_more)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_redo)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_undo)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_add_model_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_batch_change)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_click_to_generate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_copied)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_copy)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_pair)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_single)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_generating_suggestions)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_go_settings)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_hello)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_helpful)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_how_can_help)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_no_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_not_helpful)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_optimizing_prompt)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_read_aloud)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_regenerate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_searching)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_select_model)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_send_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_sending)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_thinking)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_web_search_enabled)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_you_may_also_ask)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_added_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_asr_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_chat_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_debug)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_debug_mode)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_debug_mode_desc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_embedding_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_image_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_no_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_system_prompt)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_system_prompt_desc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_tts_models)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_data_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_decompiling)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_desc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_java_only)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_details_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_details_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_done_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_empty)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract_dir)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract_dir_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extracting)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_locate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_no_results)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_permission_required)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_search_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_section_older)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_section_recent)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_select_dir)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_ascending)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_by_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_by_time)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_descending)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_newest_first)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_oldest_first)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_tab_system)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_tab_user)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_type)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_updated)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_features)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_info_failed_icon)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_install)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_install_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_loading_info)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_min_sdk)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_package)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_permissions)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_action)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_desc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_v1)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_v2)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_v3)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_version_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_index)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_issuer)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_sha256)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_subject)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_valid_from)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_valid_until)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_details_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_scheme)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_scheme_none)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_signed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_status)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_unsigned)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_target_sdk)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_unsigned_install_anyway)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_unsigned_warning)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_unsigned_warning_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_version)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_view)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_app_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_architectures)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_bzip2)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_deflate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_lzma)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_lzma2)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_store)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_add_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_add_no_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_add_unsupported_format)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_added_to)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_auto_resign_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_auto_resigned)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_changed_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_changed_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_saved_signed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_saved_unsigned)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_sign_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_compress)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_compress_done)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_compressing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_create_backup)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_deleted)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_discard_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extract)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extract_done)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extract_file_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extracting)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_7z)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_bz2)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_gz)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_xz)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_zst)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_zip)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_fast)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_fastest)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_maximum)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_normal)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_ultra)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_method)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_output_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password_optional)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password_required)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password_wrong)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_preview)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_preview_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_progress)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_removing_deleted)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_resign_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_save_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_save_only_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_save_signing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_saved)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_saving)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_signing_apk)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_by_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_by_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_calculating)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_error_max_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_error_min_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_mode)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_preview)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_size_mb)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_task_cancelled)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_task_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_task_running)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_unsaved_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_unsaved_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_updating_modified)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_use_password)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_zip_deflate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_zip_store)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_zip_zstd)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_apply)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_discard)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_edit_xml)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_save)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_save_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_save_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_search_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_unsaved_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_unsaved_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_viewer_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_xml_edit_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_xml_editor_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_back)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_back_to_parent)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename_more)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename_preview)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_cancel)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_close)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_close_search)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copied_path_to_clipboard)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copied_to_clipboard)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copy)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copy_absolute_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copy_current_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_add_connection)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_begin)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_commit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connected)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connecting)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connection_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connections)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_database)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_database_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_database_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_delete)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_delete_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_detail_back)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_export_csv)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_filter)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_filter_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_host)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_host_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_host_required)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_insert)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_invalid_port)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_manager_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_name_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_name_required)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_no_connections)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_no_recent)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_no_tables_detail)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_open_file)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_password)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_password_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_path_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_path_required)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_port)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_port_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_query_history)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_recent_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_remote_not_ready)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_remote_soon)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_rollback)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_save)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_save_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_save_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_test_connection)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_test_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_test_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_testing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type_mysql)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type_postgresql)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type_sqlite)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_user)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_user_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_value)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_value_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_decoding_resource)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_decoding_resource_desc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_cancelled)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_failed_multi)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_failed_single)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_loading_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_progress_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_selected_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_selected_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_success_single)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_deselect_all)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_details)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_action_convert_jar)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_action_merge)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_action_viewer)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_convert_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_convert_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_converting)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_decompile_error)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_decompiling)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_confirm_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_confirm_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_force)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_found)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_more)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_none)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_scanning)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_safe)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_safe_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_discard_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_apk)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_desc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_merging)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_new_file)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_no_selection)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_output_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_replace)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_result)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_select)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_option_strip_line_info)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_error)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_stage_building)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_stage_loading)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_stage_parsing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parsing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_signing_apk)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_success_apk_deferred)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_updating_dex)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_button)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_case_sensitive)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_code_prefix)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_field_prefix)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_filter_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_history)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_history_empty)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_input_label)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_integer_prefix)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_invalid_regex)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_method_prefix)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_no_results)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_path_dialog_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_path_label)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_regex)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_result_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_scope_label)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_all)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_code)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_field)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_integer)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_method)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_found)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_mode)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_parse)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_selected_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_tree_load_more)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_unsaved_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_unsaved_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_validate_error_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_viewer_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_apply_to_left)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_apply_to_right)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_cancel_compare)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_compare)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_compare_with)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_ignore_whitespace)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_layout_auto)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_left_file)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_load_large)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_nav_next)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_nav_prev)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_no_diff)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_open_large)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_pick_compare)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_right_file)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_save_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_select_two)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_side_by_side)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_too_large)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_unified_view)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_empty)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_go_up)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_select_current)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_bad_url)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_badge_m3u8)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_badge_threads)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_cancel)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_created)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_empty_url)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_not_ready)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_pause)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_progress)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_refresh)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_resume)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_save_dir)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_saved)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_start)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_threads)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_url_label)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_url_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_ai_chat)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_computer)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_download)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_ftp_mounts)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_lan)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_main_func)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_no_ftp_mounts)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_tools)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drive_usage)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_annotate_resources)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_back)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_chars)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_copy_selection)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_cut_done)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_decompile_options)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_discard_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_format_document)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_go_to_line)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_goto_line_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_ir_analysis)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_java_decompile)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_match_case)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_no_results)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_option_off)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_option_on)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_pasted)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_read_only)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_recompile)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_regex)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_regex_invalid)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_replace_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_resource_lookup)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_save)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_save_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_save_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_saved)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_saving)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_search)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_search_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_syntax_language)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_translate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_unsaved_changes)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_unsaved_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_untitled)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_whole_word)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_word_wrap)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_word_wrap_off)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_word_wrap_on)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_empty_dir)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_empty_dir_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_file_not_found)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_ftp_connection_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_ftp_invalid_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_ftp_mount_not_found)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_invalid_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_android)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_desktop_cmd)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_root_only)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_root_only_cmd)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_tcc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_permission_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_read_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_remote_connection_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_unknown)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_actual)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_clear)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compare)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compare_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compare_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compute)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_expected)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_match)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_mismatch)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_waiting)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_click_to_copy)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_computing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_copy)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_md5)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_modified)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_mount)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_apply)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_edit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_execute)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_group)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_others)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_owner)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_read)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_saved)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_write)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_remote_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_sha1)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_sha256)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_type)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_manager)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_path_input)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_anonymous)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_auth_settings)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_clients)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_connection_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_connection_info)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_download_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_no_clients)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_password)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_port)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_request_battery_exemption)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_scan_to_connect)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_test)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_test_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_test_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_testing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_config)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_error)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_running)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_status)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_stopped)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_shared_dir)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_start)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_stop)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_unreachable)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_url)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_username)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hap_details_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hap_quick_sign)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hap_sign_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_entries_collapse)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_entries_expand)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_entries_expand_more)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_folders_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_details)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_dimensions)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_dimensions_value)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_ai_image)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_generating_image)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_pick_from_gallery)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_remove_image)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_take_photo)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_user_image)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_preview_next)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_preview_previous)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_set_wallpaper)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_wallpaper_unavailable)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_input_name_invalid)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_java_decompile_failed_detail)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_alias)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_cert_hint_locked)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_cert_none)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_cert_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_create)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_debug_default)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_delete)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_delete_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_details)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_edit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_edit_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_file_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_import)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_import_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_import_jks)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_key_password)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_label)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_manage)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_none_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_password_keep_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pem_file)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_file)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_pem_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_pem_import)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_pem_invalid)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_select)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_select_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status_active)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status_locked)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status_unlocked)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_store_password)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_unlock)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_back)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_attach_file)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_clear_all)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_clear_all_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_clear_conversation)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_completed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_copied)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_copy)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_delete_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_greeting)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_input_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_just_now)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_offline)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_protocol)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_protocol_http)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_protocol_https)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_debug_info)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_connected)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_none)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_offline)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_searching)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_last_seen_just_now)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_last_seen_minutes_ago)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_code)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_error_length)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_verify_desc)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_verify_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_accept)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_file_info)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_file_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_file_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_reject)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_source_device)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_apply)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_default)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_open)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_refresh)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_screen_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_screen_transfer_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_device_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_device_name_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin_set)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_transfer_send)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_transfer_send_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_licenses_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_loading)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_menu)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_more)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_add_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_display_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_edit_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_host)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_host_webdav)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_password_optional)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_port)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_protocol)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_root_path)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_test)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_test_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_test_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_testing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_username_optional)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_move)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_move_download)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_move_upload)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_native_libraries)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_add_mount)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_always_on)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_auth_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_auth_password)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_auth_username)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_delete_mount_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_edit_mount)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_ftp_auth_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_hide_qr)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mount_added)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mount_removed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mount_updated)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mounts_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mounts_section)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_no_mounts)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_no_webdav_mounts)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_open_mount)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_open_mount_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_read_only)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_service_error)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_share_with_lan)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_empty)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_section)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_url)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ok)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_as_audio)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_as_hex)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_as_text)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_in_terminal)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_terminal_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_terminal_here)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_parent_dir)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_permission_allowed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_permission_denied)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_press_back_again_to_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_qr_scan_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_qr_scan_permission_required)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_qr_scan_point_camera)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_quick_text_editor_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_quick_text_editor_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_remote_download_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename_failed_multi)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename_target_exists)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_advanced)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_content_contains)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_content_unsupported)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_no_results)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_only_text_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_reached_limit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_results_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_save)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_save_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scan_progress)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_archive)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_archive_inner)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_change)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_empty)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_picker_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_use_this)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_searching_progress)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_stop)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_select_all)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_selected_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_auto_resign)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_auto_resign_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_export_annotate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_export_annotate_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_sign_scheme)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_sign_scheme_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_appearance)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_auto_load_all_dex)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_auto_load_all_dex_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data_confirm)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode_dark)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode_follow_system)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode_light)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_data)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_decompiler)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_default_decompiler)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_desktop_click_to_select)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_desktop_click_to_select_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_editor)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_editor_font)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_editor_font_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_file_browser)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_hide_os_junk_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_hide_os_junk_files_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language_chinese)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language_english)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language_follow_system)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_list_motion)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_list_motion_ios)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_list_motion_m3)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_show_hidden_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_show_hidden_files_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_signature_manager)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_storage_access)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_storage_access_granted)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_storage_access_not_granted)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_use_desktop_ui)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_use_desktop_ui_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_enabled)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_enabled_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_expand_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_expand_files_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_max_lines)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_max_lines_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_max_lines_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_install_directly)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_uninstall_then_install)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_apply_edit_actions)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_discard_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_edit_actions)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_remove_line_directives)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_remove_line_empty)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_remove_line_summary)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_save_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_unsaved_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_unsaved_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_discard)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_go)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_go_to_addr)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_modifications)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_no_dynamic)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_no_sections)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_no_symbols)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_nothing)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_ok)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_patches_badge)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save_exit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_saving)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_search_symbols)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_deps)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_hex)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_overview)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_sections)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_symbols)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_unsaved_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_unsaved_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_viewer_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort_by_name)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort_by_size)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort_by_time)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_speed_b)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_speed_kb)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_speed_mb)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_affected)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_data)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_edit)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_editor_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_indexes)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_no_tables)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_open)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_open_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_read_only)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_rows)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_run)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_save_as)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_save_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_save_success)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_sql)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_sql_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_structure)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_tables)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_triggers)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_views)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_all_files)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_body)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_cancelled)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_continue)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_body)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_choose_folder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sync_directory)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_system_open)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_system_open_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_cmd)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_follow_system)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_only_windows)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_powershell)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_type)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_apk_info_failed_detail)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_copied_to)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_install_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_moved_to)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_apply_remaining)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_keep_both)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_replace)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_skip)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_skipped_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_copy_done)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_copy_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_copying)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_download_done)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_download_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_downloading)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_failed_multi)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_failed_single)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_files_count)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_ftp_download_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_ftp_upload_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_move_done)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_move_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_moving)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_remote_download_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_remote_upload_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_upload_done)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_upload_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_uploading)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_action)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_auto)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_chars)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_clear)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_copy)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_input_hint)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_result)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_result_placeholder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_service)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_source)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_swap)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_target)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_type_folder)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_type_unknown)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_unsupported_archive_operation)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_unsupported_preview_type)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_available)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_check)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_checking)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_current)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_download)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_downloaded)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_downloading)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_no_package)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_no_release)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_open)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_open_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_retry)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_saved)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_verifying)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_version)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_upload)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_view_contents)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_webdav_mount)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_webdav_test_failed)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_welcome_toast)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_work_dir)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_xml_archive_auto_sign)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_xml_archive_update_message)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                  libshared_kref_org_jetbrains_compose_resources_StringResource (*get_xml_archive_update_title)(libshared_kref_fileharbor_shared_generated_resources_Res_string thiz);
                } string;
                libshared_KType* (*_type)(void);
                libshared_kref_fileharbor_shared_generated_resources_Res (*_instance)();
              } Res;
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_app)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_copyright)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_opensource_licenses)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_opensource_licenses_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_about_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_ai)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_more)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_redo)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_action_undo)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_add_model_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_batch_change)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_click_to_generate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_copied)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_copy)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_pair)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_delete_single)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_generating_suggestions)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_go_settings)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_hello)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_helpful)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_how_can_help)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_no_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_not_helpful)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_optimizing_prompt)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_read_aloud)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_regenerate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_searching)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_select_model)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_send_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_sending)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_thinking)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_web_search_enabled)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_chat_you_may_also_ask)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_added_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_asr_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_chat_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_debug)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_debug_mode)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_debug_mode_desc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_embedding_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_image_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_no_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_system_prompt)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_system_prompt_desc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ai_settings_tts_models)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_data_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_decompiling)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_desc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_decompile_java_only)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_details_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_details_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_done_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_empty)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract_dir)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract_dir_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extract_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_extracting)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_locate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_no_results)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_permission_required)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_search_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_section_older)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_section_recent)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_select_dir)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_ascending)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_by_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_by_time)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_descending)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_newest_first)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_sort_oldest_first)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_tab_system)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_tab_user)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_type)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_extractor_updated)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_features)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_info_failed_icon)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_install)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_install_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_loading_info)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_min_sdk)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_package)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_permissions)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_action)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_desc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_v1)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_v2)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_v3)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_sign_version_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_index)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_issuer)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_sha256)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_subject)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_valid_from)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_cert_valid_until)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_details_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_scheme)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_scheme_none)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_signed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_status)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signature_unsigned)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_signing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_target_sdk)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_unsigned_install_anyway)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_unsigned_warning)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_unsigned_warning_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_version)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_apk_view)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_app_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_architectures)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_bzip2)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_deflate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_lzma)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_lzma2)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_7z_store)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_add_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_add_no_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_add_unsupported_format)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_added_to)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_auto_resign_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_auto_resigned)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_changed_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_changed_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_saved_signed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_saved_unsigned)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_apk_sign_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_compress)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_compress_done)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_compressing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_create_backup)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_deleted)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_discard_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extract)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extract_done)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extract_file_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_extracting)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_7z)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_bz2)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_gz)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_xz)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_tar_zst)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_format_zip)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_fast)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_fastest)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_maximum)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_normal)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_level_ultra)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_method)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_output_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password_optional)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password_required)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_password_wrong)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_preview)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_preview_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_progress)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_removing_deleted)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_resign_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_save_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_save_only_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_save_signing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_saved)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_saving)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_signing_apk)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_by_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_by_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_calculating)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_error_max_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_error_min_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_mode)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_preview)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_split_size_mb)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_task_cancelled)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_task_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_task_running)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_unsaved_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_unsaved_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_updating_modified)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_use_password)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_zip_deflate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_zip_store)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_archive_zip_zstd)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_apply)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_discard)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_edit_xml)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_save)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_save_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_save_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_search_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_unsaved_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_unsaved_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_viewer_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_xml_edit_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_arsc_xml_editor_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_back)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_back_to_parent)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename_more)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_batch_rename_preview)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_cancel)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_close)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_close_search)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copied_path_to_clipboard)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copied_to_clipboard)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copy)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copy_absolute_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_copy_current_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_add_connection)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_begin)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_commit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connected)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connecting)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connection_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_connections)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_database)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_database_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_database_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_delete)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_delete_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_detail_back)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_export_csv)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_filter)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_filter_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_host)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_host_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_host_required)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_insert)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_invalid_port)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_manager_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_name_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_name_required)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_no_connections)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_no_recent)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_no_tables_detail)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_open_file)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_password)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_password_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_path_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_path_required)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_port)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_port_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_query_history)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_recent_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_remote_not_ready)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_remote_soon)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_rollback)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_save)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_save_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_save_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_test_connection)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_test_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_test_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_testing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type_mysql)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type_postgresql)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_type_sqlite)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_user)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_user_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_value)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_db_value_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_decoding_resource)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_decoding_resource_desc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_cancelled)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_failed_multi)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_failed_single)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_loading_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_progress_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_selected_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_selected_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_delete_success_single)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_deselect_all)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_details)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_action_convert_jar)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_action_merge)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_action_viewer)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_convert_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_convert_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_converting)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_decompile_error)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_decompiling)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_confirm_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_confirm_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_force)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_found)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_more)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_none)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_refs_scanning)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_safe)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_safe_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_delete_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_discard_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_apk)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_desc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_merging)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_new_file)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_no_selection)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_output_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_replace)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_result)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_select)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_merge_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_option_strip_line_info)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_error)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_stage_building)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_stage_loading)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parse_stage_parsing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_parsing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_signing_apk)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_success_apk_deferred)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_save_updating_dex)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_button)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_case_sensitive)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_code_prefix)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_field_prefix)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_filter_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_history)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_history_empty)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_input_label)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_integer_prefix)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_invalid_regex)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_method_prefix)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_no_results)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_path_dialog_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_path_label)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_regex)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_result_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_scope_label)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_all)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_code)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_field)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_integer)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_search_type_method)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_found)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_mode)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_parse)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_select_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_selected_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_tree_load_more)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_unsaved_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_unsaved_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_validate_error_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_dex_viewer_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_apply_to_left)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_apply_to_right)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_cancel_compare)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_compare)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_compare_with)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_ignore_whitespace)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_layout_auto)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_left_file)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_load_large)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_nav_next)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_nav_prev)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_no_diff)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_open_large)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_pick_compare)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_right_file)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_save_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_select_two)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_side_by_side)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_too_large)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_diff_unified_view)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_empty)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_go_up)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_select_current)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_directory_picker_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_bad_url)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_badge_m3u8)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_badge_threads)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_cancel)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_created)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_empty_url)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_not_ready)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_pause)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_progress)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_refresh)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_resume)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_save_dir)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_saved)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_start)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_threads)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_url_label)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_download_center_url_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_ai_chat)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_computer)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_download)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_ftp_mounts)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_lan)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_main_func)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_no_ftp_mounts)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drawer_tools)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_drive_usage)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_annotate_resources)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_back)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_chars)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_copy_selection)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_cut_done)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_decompile_options)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_discard_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_format_document)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_go_to_line)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_goto_line_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_ir_analysis)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_java_decompile)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_match_case)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_no_results)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_option_off)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_option_on)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_pasted)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_read_only)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_recompile)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_regex)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_regex_invalid)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_replace_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_resource_lookup)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_save)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_save_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_save_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_saved)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_saving)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_search)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_search_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_syntax_language)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_translate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_unsaved_changes)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_unsaved_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_untitled)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_whole_word)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_word_wrap)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_word_wrap_off)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_editor_word_wrap_on)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_empty_dir)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_empty_dir_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_file_not_found)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_ftp_connection_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_ftp_invalid_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_ftp_mount_not_found)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_invalid_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_android)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_desktop_cmd)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_root_only)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_root_only_cmd)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_no_permission_tcc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_permission_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_read_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_remote_connection_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_error_unknown)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_actual)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_clear)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compare)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compare_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compare_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_compute)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_expected)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_match)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_mismatch)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_checksum_waiting)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_click_to_copy)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_computing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_copy)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_md5)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_modified)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_mount)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_apply)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_edit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_execute)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_group)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_others)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_owner)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_read)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_saved)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_permission_write)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_remote_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_sha1)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_sha256)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_detail_type)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_manager)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_file_path_input)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_anonymous)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_auth_settings)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_clients)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_connection_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_connection_info)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_download_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_no_clients)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_password)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_port)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_request_battery_exemption)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_scan_to_connect)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_test)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_test_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_test_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_self_testing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_config)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_error)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_running)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_status)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_stopped)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_server_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_shared_dir)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_start)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_stop)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_unreachable)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_url)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ftp_username)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hap_details_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hap_sign_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_entries_collapse)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_entries_expand)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_entries_expand_more)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_hidden_folders_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_details)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_dimensions)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_dimensions_value)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_ai_image)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_generating_image)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_pick_from_gallery)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_remove_image)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_take_photo)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_picker_user_image)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_preview_next)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_preview_previous)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_set_wallpaper)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_image_wallpaper_unavailable)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_input_name_invalid)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_java_decompile_failed_detail)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_alias)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_cert_hint_locked)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_cert_none)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_cert_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_create)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_debug_default)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_delete)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_delete_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_details)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_edit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_edit_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_file_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_import)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_import_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_import_jks)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_key_password)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_label)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_manage)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_none_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_password_keep_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pem_file)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_file)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_pem_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_pem_import)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_pk8_pem_invalid)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_select)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_select_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status_active)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status_locked)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_status_unlocked)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_store_password)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_keystore_unlock)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_back)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_attach_file)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_clear_all)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_clear_all_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_clear_conversation)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_completed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_copied)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_copy)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_delete_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_greeting)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_input_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_just_now)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_offline)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_protocol)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_protocol_http)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_chat_protocol_https)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_debug_info)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_connected)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_none)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_offline)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_device_searching)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_last_seen_just_now)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_last_seen_minutes_ago)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_code)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_error_length)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_verify_desc)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_pin_verify_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_accept)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_file_info)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_file_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_file_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_reject)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_source_device)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_receive_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_apply)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_default)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_open)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_recv_dir_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_refresh)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_screen_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_screen_transfer_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_device_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_device_name_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin_set)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_pin_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_settings_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_transfer_send)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_lan_transfer_send_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_licenses_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_loading)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_menu)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_more)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_add_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_display_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_edit_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_host)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_host_webdav)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_password_optional)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_port)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_protocol)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_root_path)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_test)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_test_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_test_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_testing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_mount_dialog_username_optional)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_move)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_move_download)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_move_upload)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_native_libraries)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_add_mount)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_always_on)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_auth_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_auth_password)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_auth_username)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_delete_mount_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_edit_mount)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_ftp_auth_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_hide_qr)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mount_added)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mount_removed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mount_updated)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mounts_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_mounts_section)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_no_mounts)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_no_webdav_mounts)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_open_mount)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_open_mount_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_read_only)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_service_error)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_share_with_lan)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_empty)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_section)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_network_share_webdav_url)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_ok)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_as_audio)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_as_hex)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_as_text)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_in_terminal)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_terminal_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_open_terminal_here)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_parent_dir)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_permission_allowed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_permission_denied)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_press_back_again_to_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_qr_scan_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_qr_scan_permission_required)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_qr_scan_point_camera)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_quick_text_editor_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_quick_text_editor_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_remote_download_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename_failed_multi)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename_target_exists)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_rename_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_advanced)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_content_contains)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_content_unsupported)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_no_results)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_only_text_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_reached_limit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_results_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_save)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_save_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scan_progress)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_archive)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_archive_inner)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_change)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_empty)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_picker_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_scope_use_this)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_searching_progress)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_search_stop)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_select_all)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_selected_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_auto_resign)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_auto_resign_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_export_annotate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_export_annotate_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_sign_scheme)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_apk_sign_scheme_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_appearance)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_auto_load_all_dex)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_auto_load_all_dex_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data_confirm)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_clear_data_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode_dark)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode_follow_system)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_dark_mode_light)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_data)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_decompiler)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_default_decompiler)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_desktop_click_to_select)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_desktop_click_to_select_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_editor)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_editor_font)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_editor_font_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_file_browser)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_hide_os_junk_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_hide_os_junk_files_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language_chinese)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language_english)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_language_follow_system)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_list_motion)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_list_motion_ios)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_list_motion_m3)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_show_hidden_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_show_hidden_files_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_signature_manager)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_storage_access)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_storage_access_granted)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_storage_access_not_granted)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_use_desktop_ui)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_use_desktop_ui_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_enabled)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_enabled_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_expand_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_expand_files_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_max_lines)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_max_lines_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_settings_xml_annotate_max_lines_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_install_directly)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_signature_mismatch_uninstall_then_install)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_apply_edit_actions)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_discard_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_edit_actions)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_remove_line_directives)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_remove_line_empty)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_remove_line_summary)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_save_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_unsaved_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_smali_unsaved_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_discard)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_go)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_go_to_addr)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_modifications)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_no_dynamic)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_no_sections)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_no_symbols)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_nothing)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_ok)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_patches_badge)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save_exit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_save_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_saving)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_search_symbols)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_deps)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_hex)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_overview)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_sections)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_tab_symbols)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_unsaved_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_unsaved_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_so_viewer_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort_by_name)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort_by_size)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sort_by_time)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_speed_b)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_speed_kb)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_speed_mb)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_affected)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_data)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_edit)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_editor_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_indexes)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_no_tables)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_open)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_open_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_read_only)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_rows)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_run)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_save_as)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_save_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_save_success)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_sql)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_sql_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_structure)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_tables)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_triggers)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sqlite_views)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_all_files)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_body)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_cancelled)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_continue)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_android_data_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_body)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_choose_folder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_storage_access_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_sync_directory)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_system_open)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_system_open_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_cmd)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_follow_system)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_only_windows)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_powershell)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_terminal_type)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_apk_info_failed_detail)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_copied_to)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_install_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_toast_moved_to)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_apply_remaining)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_keep_both)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_replace)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_skip)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_skipped_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_conflict_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_copy_done)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_copy_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_copying)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_download_done)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_download_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_downloading)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_failed_multi)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_failed_single)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_files_count)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_ftp_download_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_ftp_upload_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_move_done)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_move_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_moving)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_remote_download_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_remote_upload_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_upload_done)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_upload_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_transfer_uploading)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_action)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_auto)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_chars)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_clear)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_copy)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_input_hint)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_result)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_result_placeholder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_service)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_source)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_swap)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_target)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_translate_title)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_type_folder)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_type_unknown)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_unsupported_archive_operation)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_unsupported_preview_type)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_available)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_check)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_checking)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_current)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_download)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_downloaded)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_downloading)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_no_package)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_no_release)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_open)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_open_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_retry)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_saved)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_verifying)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_update_version)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_upload)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_view_contents)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_webdav_mount)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_webdav_test_failed)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_welcome_toast)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_work_dir)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_xml_archive_auto_sign)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_xml_archive_update_message)();
              libshared_kref_org_jetbrains_compose_resources_StringResource (*get_xml_archive_update_title)();
              libshared_KInt (*fileharbor_shared_generated_resources_Res$stableprop_getter)();
              libshared_KInt (*fileharbor_shared_generated_resources_Res_string$stableprop_getter)();
            } resources;
          } generated;
        } shared;
      } fileharbor;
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
          libshared_KInt (*java_io_File$stableprop_getter)();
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
          libshared_KInt (*java_security_MessageDigest$stableprop_getter)();
          libshared_KInt (*java_security_NoSuchAlgorithmException$stableprop_getter)();
        } security;
      } java;
      struct {
        struct {
          struct {
            struct {
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_org_jetbrains_compose_resources_StringResource_Companion (*_instance)();
                  const char* (*get_locale)(libshared_kref_org_jetbrains_compose_resources_StringResource_Companion thiz);
                  void (*set_locale)(libshared_kref_org_jetbrains_compose_resources_StringResource_Companion thiz, const char* set);
                } Companion;
                libshared_KType* (*_type)(void);
                libshared_kref_org_jetbrains_compose_resources_StringResource (*StringResource)(const char* en, const char* zh);
                const char* (*get_en)(libshared_kref_org_jetbrains_compose_resources_StringResource thiz);
                const char* (*get_zh)(libshared_kref_org_jetbrains_compose_resources_StringResource thiz);
                const char* (*resolve)(libshared_kref_org_jetbrains_compose_resources_StringResource thiz);
              } StringResource;
              const char* (*getString)(libshared_kref_org_jetbrains_compose_resources_StringResource resource, libshared_kref_kotlin_Array formatArgs);
              libshared_KInt (*org_jetbrains_compose_resources_StringResource$stableprop_getter)();
            } resources;
          } compose;
        } jetbrains;
      } org;
      struct {
        struct {
          struct {
            struct {
              struct {
                struct {
                  struct {
                    libshared_kref_zhiqiu_app_fileharbor_core_util_SortField (*get)(); /* enum entry for NAME. */
                  } NAME;
                  struct {
                    libshared_kref_zhiqiu_app_fileharbor_core_util_SortField (*get)(); /* enum entry for SIZE. */
                  } SIZE;
                  struct {
                    libshared_kref_zhiqiu_app_fileharbor_core_util_SortField (*get)(); /* enum entry for LAST_MODIFIED. */
                  } LAST_MODIFIED;
                  libshared_KType* (*_type)(void);
                } SortField;
                struct {
                  struct {
                    libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder (*get)(); /* enum entry for ASCENDING. */
                  } ASCENDING;
                  struct {
                    libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder (*get)(); /* enum entry for DESCENDING. */
                  } DESCENDING;
                  libshared_KType* (*_type)(void);
                } SortOrder;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig (*SortConfig)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortField field, libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder order);
                  libshared_kref_zhiqiu_app_fileharbor_core_util_SortField (*get_field)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz);
                  libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder (*get_order)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz);
                  libshared_kref_zhiqiu_app_fileharbor_core_util_SortField (*component1)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz);
                  libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder (*component2)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz);
                  libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig (*copy)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz, libshared_kref_zhiqiu_app_fileharbor_core_util_SortField field, libshared_kref_zhiqiu_app_fileharbor_core_util_SortOrder order);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_core_util_SortConfig thiz);
                } SortConfig;
                libshared_KInt (*zhiqiu_app_fileharbor_core_util_SortConfig$stableprop_getter)();
              } util;
            } core;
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
              libshared_KInt (*zhiqiu_app_fileharbor_download_DownloadEngine$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_DownloadTaskInfo$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Playlist$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Segment$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Variant$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_DownloadEngine$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_DownloadTaskInfo$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Playlist$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Segment$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Variant$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_DownloadEngine$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_DownloadTaskInfo$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_MediaInfo$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Playlist$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Segment$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_download_M3u8Parser_Variant$stableprop_getter__)();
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
                  void (*dexJava)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* descriptor, libshared_kref_kotlin_Function1 callback);
                  void (*extractMember)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* filePath, const char* member, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz);
                  void (*smaliAssemble)(libshared_kref_zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule thiz, const char* smaliText, const char* outPath, libshared_kref_kotlin_Function1 callback);
                } ApkAnalyzerNativeModule;
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_apkanalyzer_ApkAnalyzerNativeModule$stableprop_getter)();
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
                  void (*listArchiveChildren)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* zipPath, const char* innerPath, libshared_kref_kotlin_Function1 callback);
                  void (*listEntries)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz, const char* zipPath, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule thiz);
                } ArchiveNativeModule;
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_archive_ArchiveNativeModule$stableprop_getter)();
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
                  void (*hashFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz, const char* path, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz);
                  void (*randomBytes)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz, libshared_KInt size, libshared_kref_kotlin_Function1 callback);
                  void (*sha256)(libshared_kref_zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule thiz, const char* dataBase64, libshared_kref_kotlin_Function1 callback);
                } CryptoNativeModule;
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_crypto_CryptoNativeModule$stableprop_getter)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_database_DatabaseNativeModule$stableprop_getter)();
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
                  libshared_kref_kotlin_collections_Map (*createExternalModules)(libshared_kref_zhiqiu_app_fileharbor_ohos_download_DownloadComposePager thiz);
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_download_DownloadComposePager$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_download_DownloadComposePager$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_download_DownloadNativeModule$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_download_DownloadTaskInfo$stableprop_getter_)();
              } download;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry (*FileEntry)(const char* name, const char* path, libshared_KBoolean isDir, libshared_KLong size, libshared_KLong modified, const char* modifiedLabel);
                  libshared_KBoolean (*get_isDir)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*get_modified)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*get_modifiedLabel)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*get_name)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*get_path)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*get_size)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KBoolean (*component3)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*component4)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_KLong (*component5)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*component6)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry (*copy)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz, const char* name, const char* path, libshared_KBoolean isDir, libshared_KLong size, libshared_KLong modified, const char* modifiedLabel);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileEntry thiz);
                } FileEntry;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager (*FileManagerComposePager)();
                  libshared_kref_kotlin_collections_Map (*createExternalModules)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager thiz);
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
                  void (*copyPath)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_kref_kotlin_Function1 callback);
                  void (*createDirectory)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* parent, const char* name, libshared_kref_kotlin_Function1 callback);
                  void (*getRoots)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*listDirectory)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_kref_kotlin_Function1 callback);
                  const char* (*moduleName)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz);
                  void (*operate)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* op, const char* source, const char* parent, const char* name, libshared_kref_kotlin_Function1 callback, libshared_KBoolean overwrite);
                  void (*pickDirectory)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  const char* (*readChunk)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_KLong offset, libshared_KInt length);
                  void (*readText)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, libshared_kref_kotlin_Function1 callback);
                  const char* (*syncFileOp)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, libshared_kref_com_tencent_kuikly_core_nvi_serialization_json_JSONObject args);
                  void (*watchAppearance)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  void (*writeText)(libshared_kref_zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule thiz, const char* path, const char* text, libshared_kref_kotlin_Function1 callback);
                } FileManagerNativeModule;
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter_____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter_______)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ApkOverview$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ChangedPath$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_CompareContent$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_ContainerPath$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_DiffRow$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FeatureAction$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileEntry$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerComposePager$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileManagerNativeModule$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Actions$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Apk$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_BatchProcess$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CompressOptions$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Confirm$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Conflict$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_CreateFolder$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Detail$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Drawer$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_ExtractPassword$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_More$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_PreviewLoading$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_RegularFile$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Running$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SearchScope$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_SignatureDetails$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Sort$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileMenu_Theme$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileOperationQueue$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_FileRequest$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuLabels$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_MenuOption$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMount$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RemoteMountStore$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Signature$stableprop_getter_________)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_filemanager_RowItem_Text$stableprop_getter_________)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_ftpclient_FtpClientNativeModule$stableprop_getter)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_ftpserver_FtpServerNativeModule$stableprop_getter)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_http_HttpNativeModule$stableprop_getter)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_httpserver_HttpServerNativeModule$stableprop_getter)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_Close$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyph$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs$stableprop_getter)();
                void (*dslVectorIcon)(libshared_kref_com_tencent_kuikly_core_base_ViewContainer thiz, libshared_kref_zhiqiu_app_fileharbor_ohos_icons_VectorGlyph glyph, libshared_kref_com_tencent_kuikly_core_base_Color color, libshared_KFloat size);
                libshared_kref_kotlin_collections_List (*parseSvgPath)(const char* d, libshared_KFloat scale);
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_Close$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyph$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_Close$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyph$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_Close$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_CubicTo$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_LineTo$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_MoveTo$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_PathOp_QuadTo$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyph$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_icons_VectorGlyphs$stableprop_getter___)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_lan_LanDiscoveryNativeModule$stableprop_getter)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_media_MediaNativeModule$stableprop_getter)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_scan_ScanNativeModule$stableprop_getter)();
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
                  const char* (*keyJson)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey key);
                  libshared_kref_kotlin_collections_List (*list)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz);
                  void (*load)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz);
                  void (*pickAndImportJks)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* name, const char* alias, const char* storePassword, const char* keyPassword, libshared_kref_kotlin_Function2 onResult);
                  libshared_kref_zhiqiu_app_fileharbor_signature_SignatureKey (*remove)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* id);
                  void (*removeListener)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, libshared_kref_kotlin_Function0 listener);
                  void (*select)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureBridge thiz, const char* id);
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
                  void (*packageJob)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, const char* method, const char* input, const char* key, const char* member, const char* replacement, libshared_kref_kotlin_Function1 callback);
                  void (*pickJksFile)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, libshared_kref_kotlin_Function1 callback);
                  const char* (*readFileBase64)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, const char* path);
                  void (*verifyJks)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule thiz, const char* filePath, const char* alias, const char* storePassword, const char* keyPassword, libshared_kref_kotlin_Function1 callback);
                } SignatureNativeModule;
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase (*SignaturePagerBase)();
                  void (*closePager)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase thiz);
                  libshared_kref_kotlin_collections_Map (*createExternalModules)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase thiz);
                  void (*created)(libshared_kref_zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase thiz);
                } SignaturePagerBase;
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureBridge$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureManagementPager$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePickerPager$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureBridge$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureManagementPager$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePickerPager$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureBridge$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureManagementPager$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePickerPager$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureBridge$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureManagementPager$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePickerPager$stableprop_getter___)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureBridge$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureManagementPager$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignatureNativeModule$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePagerBase$stableprop_getter____)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_signature_SignaturePickerPager$stableprop_getter____)();
              } signature;
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager (*TextEditorComposePager)();
                  libshared_kref_kotlin_collections_Map (*createExternalModules)(libshared_kref_zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager thiz);
                  void (*willInit)(libshared_kref_zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager thiz);
                } TextEditorComposePager;
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_SimpleSyntaxHighlighter$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_SimpleSyntaxHighlighter_Rules$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager$stableprop_getter)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_SimpleSyntaxHighlighter$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_SimpleSyntaxHighlighter_Rules$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager$stableprop_getter_)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_SimpleSyntaxHighlighter$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_SimpleSyntaxHighlighter_Rules$stableprop_getter__)();
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_texteditor_TextEditorComposePager$stableprop_getter__)();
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
                libshared_KInt (*zhiqiu_app_fileharbor_ohos_webdav_WebDavClientNativeModule$stableprop_getter)();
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
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_FileHarborHomePager$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosBridge$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosTheme$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_FileHarborHomePager$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosBridge$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosTheme$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_FileHarborHomePager$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosBridge$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosTheme$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_FileHarborHomePager$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosBridge$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_ohos_OhosTheme$stableprop_getter___)();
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
              libshared_KInt (*zhiqiu_app_fileharbor_signature_DerNode$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapBlockIds$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlock$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockBuilder$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockParser$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignatureInspector$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapZipLayout$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureCertificate$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureDetails$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureJson$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureKey$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureManager$stableprop_getter)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_DerNode$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapBlockIds$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlock$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockBuilder$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockParser$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignatureInspector$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapZipLayout$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureCertificate$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureDetails$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureJson$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureKey$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureManager$stableprop_getter_)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_DerNode$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapBlockIds$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlock$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockBuilder$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockParser$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignatureInspector$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapZipLayout$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureCertificate$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureDetails$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureJson$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureKey$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureManager$stableprop_getter__)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_DerNode$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapBlockIds$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlock$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockBuilder$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockParser$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignatureInspector$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapZipLayout$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureCertificate$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureDetails$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureJson$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureKey$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureManager$stableprop_getter___)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_DerNode$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapBlockIds$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlock$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockBuilder$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockParser$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignatureInspector$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapZipLayout$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureCertificate$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureDetails$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureJson$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureKey$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureManager$stableprop_getter____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_DerNode$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapBlockIds$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlock$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockBuilder$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignBlockParser$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapSignatureInspector$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_HapZipLayout$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureCertificate$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureDetails$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureJson$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureKey$stableprop_getter_____)();
              libshared_KInt (*zhiqiu_app_fileharbor_signature_SignatureManager$stableprop_getter_____)();
            } signature;
            struct {
              struct {
                struct {
                  struct {
                    libshared_KType* (*_type)(void);
                    libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment (*BreadcrumbSegment)(const char* label, const char* path);
                    const char* (*get_label)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz);
                    const char* (*get_path)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz);
                    const char* (*component1)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz);
                    const char* (*component2)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz);
                    libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment (*copy)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz, const char* label, const char* path);
                    libshared_KBoolean (*equals)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz, libshared_kref_kotlin_Any other);
                    libshared_KInt (*hashCode)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz);
                    const char* (*toString)(libshared_kref_zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment thiz);
                  } BreadcrumbSegment;
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter_)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter_)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter__)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter__)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter___)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter___)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter____)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter____)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter_____)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter_____)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter______)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter______)();
                  libshared_kref_kotlin_collections_List (*splitPathForBreadcrumb)(const char* path);
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter_______)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter_______)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter________)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter________)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter_________)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter_________)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter__________)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter__________)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_BreadcrumbSegment$stableprop_getter___________)();
                  libshared_KInt (*zhiqiu_app_fileharbor_ui_screen_filelist_CompareAction$stableprop_getter___________)();
                } filelist;
              } screen;
            } ui;
          } fileharbor;
        } app;
        struct {
          struct {
            struct {
              struct {
                struct {
                  libshared_KType* (*_type)(void);
                  libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors (*OinkColors)(libshared_KULong bg, libshared_KULong surface, libshared_KULong card, libshared_KULong raised, libshared_KULong well, libshared_KULong well2, libshared_KULong wellHi, libshared_KULong fill, libshared_KULong fillHover, libshared_KULong hover, libshared_KULong pop, libshared_KULong thumb, libshared_KULong line, libshared_KULong line2, libshared_KULong hi, libshared_KULong scrim, libshared_KULong text, libshared_KULong text2, libshared_KULong text3, libshared_KULong inverse, libshared_KULong inverseHover, libshared_KULong onInverse, libshared_KULong accent, libshared_KULong accentDeep, libshared_KULong onAccent, libshared_KULong accentHover, libshared_KULong accentSoft, libshared_KULong accentRing, libshared_KULong accentText, libshared_KULong accentTint, libshared_KULong accentTint2, libshared_KULong accentFill, libshared_KULong accentFillHover, libshared_KULong success, libshared_KULong successText, libshared_KULong successSoft, libshared_KULong warning, libshared_KULong warningText, libshared_KULong warningSoft, libshared_KULong danger, libshared_KULong dangerText, libshared_KULong dangerSoft, libshared_KULong dangerSoft2, libshared_KULong info, libshared_KULong infoText, libshared_KULong infoSoft);
                  libshared_KULong (*get_accent)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentDeep)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentFill)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentFillHover)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentHover)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentRing)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentSoft)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentText)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentTint)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_accentTint2)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_bg)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_card)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_danger)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_dangerSoft)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_dangerSoft2)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_dangerText)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_fill)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_fillHover)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_hi)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_hover)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_info)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_infoSoft)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_infoText)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_inverse)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_inverseHover)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KBoolean (*get_isDark)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_line)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_line2)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_onAccent)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_onInverse)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_pop)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_raised)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_scrim)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_scrollbar)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_scrollbarHover)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_success)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_successSoft)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_successText)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_surface)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_text)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_text2)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_text3)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_thumb)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_warning)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_warningSoft)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_warningText)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_well)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_well2)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*get_wellHi)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component1)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component10)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component11)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component12)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component13)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component14)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component15)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component16)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component17)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component18)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component19)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component2)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component20)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component21)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component22)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component23)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component24)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component25)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component26)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component27)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component28)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component29)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component3)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component30)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component31)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component32)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component33)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component34)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component35)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component36)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component37)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component38)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component39)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component4)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component40)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component41)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component42)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component43)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component44)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component45)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component46)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component5)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component6)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component7)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component8)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_KULong (*component9)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors (*copy)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz, libshared_KULong bg, libshared_KULong surface, libshared_KULong card, libshared_KULong raised, libshared_KULong well, libshared_KULong well2, libshared_KULong wellHi, libshared_KULong fill, libshared_KULong fillHover, libshared_KULong hover, libshared_KULong pop, libshared_KULong thumb, libshared_KULong line, libshared_KULong line2, libshared_KULong hi, libshared_KULong scrim, libshared_KULong text, libshared_KULong text2, libshared_KULong text3, libshared_KULong inverse, libshared_KULong inverseHover, libshared_KULong onInverse, libshared_KULong accent, libshared_KULong accentDeep, libshared_KULong onAccent, libshared_KULong accentHover, libshared_KULong accentSoft, libshared_KULong accentRing, libshared_KULong accentText, libshared_KULong accentTint, libshared_KULong accentTint2, libshared_KULong accentFill, libshared_KULong accentFillHover, libshared_KULong success, libshared_KULong successText, libshared_KULong successSoft, libshared_KULong warning, libshared_KULong warningText, libshared_KULong warningSoft, libshared_KULong danger, libshared_KULong dangerText, libshared_KULong dangerSoft, libshared_KULong dangerSoft2, libshared_KULong info, libshared_KULong infoText, libshared_KULong infoSoft);
                  libshared_KBoolean (*equals)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz, libshared_kref_kotlin_Any other);
                  libshared_KInt (*hashCode)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                  const char* (*toString)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors thiz);
                } OinkColors;
                struct {
                  struct {
                    libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent (*get)(); /* enum entry for Pink. */
                  } Pink;
                  struct {
                    libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent (*get)(); /* enum entry for Orange. */
                  } Orange;
                  struct {
                    libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent (*get)(); /* enum entry for Amber. */
                  } Amber;
                  struct {
                    libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent (*get)(); /* enum entry for Blue. */
                  } Blue;
                  struct {
                    libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent (*get)(); /* enum entry for Violet. */
                  } Violet;
                  libshared_KType* (*_type)(void);
                  const char* (*get_label)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent thiz);
                } OinkAccent;
                libshared_kref_androidx_compose_runtime_ProvidableCompositionLocal (*get_LocalOinkColors)();
                libshared_kref_androidx_compose_runtime_ProvidableCompositionLocal (*get_LocalOinkContentColor)();
                libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors (*oinkDarkColors)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent accent);
                libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors (*oinkDarkColors_)(libshared_KULong accent);
                libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors (*oinkLightColors)(libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkAccent accent);
                libshared_kref_zhiqiu_applewidgets_kmp_oink_theme_OinkColors (*oinkLightColors_)(libshared_KULong accent);
                libshared_KInt (*zhiqiu_applewidgets_kmp_oink_theme_OinkColors$stableprop_getter)();
              } theme;
            } oink;
          } kmp;
        } applewidgets;
        struct {
          struct {
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Kotlin. */
            } Kotlin;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Java. */
            } Java;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Python. */
            } Python;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for JavaScript. */
            } JavaScript;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for TypeScript. */
            } TypeScript;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for ArkTS. */
            } ArkTS;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for JSON. */
            } JSON;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for XML. */
            } XML;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for HTML. */
            } HTML;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for CSS. */
            } CSS;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for C. */
            } C;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for CPlus. */
            } CPlus;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Go. */
            } Go;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Rust. */
            } Rust;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Swift. */
            } Swift;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Shell. */
            } Shell;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Batch. */
            } Batch;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for PowerShell. */
            } PowerShell;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for SQL. */
            } SQL;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Markdown. */
            } Markdown;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Log. */
            } Log;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Ini. */
            } Ini;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Toml. */
            } Toml;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Yaml. */
            } Yaml;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for Smali. */
            } Smali;
            struct {
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*get)(); /* enum entry for PlainText. */
            } PlainText;
            struct {
              libshared_KType* (*_type)(void);
              libshared_kref_zhiqiu_codeeditor_EditorLanguage_Companion (*_instance)();
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*fromExtension)(libshared_kref_zhiqiu_codeeditor_EditorLanguage_Companion thiz, const char* ext);
              libshared_kref_zhiqiu_codeeditor_EditorLanguage (*fromFileName)(libshared_kref_zhiqiu_codeeditor_EditorLanguage_Companion thiz, const char* fileName);
            } Companion;
            libshared_KType* (*_type)(void);
            libshared_kref_kotlin_collections_List (*get_extensions)(libshared_kref_zhiqiu_codeeditor_EditorLanguage thiz);
          } EditorLanguage;
          struct {
            struct {
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules_Companion (*_instance)();
                libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules (*forLanguage)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules_Companion thiz, libshared_kref_zhiqiu_codeeditor_EditorLanguage language);
              } Companion;
              libshared_KType* (*_type)(void);
              libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules (*HighlightRules)(libshared_kref_kotlin_collections_Set keywords, libshared_kref_kotlin_collections_Set types, const char* lineComment, const char* blockCommentStart, const char* blockCommentEnd, libshared_kref_kotlin_collections_List stringDelimiters, libshared_kref_kotlin_text_Regex numberPattern, libshared_KBoolean nestedBlockComments, libshared_kref_kotlin_collections_Set multiLineStringDelimiters, libshared_KBoolean stringsMaySpanLines);
              const char* (*get_blockCommentEnd)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              const char* (*get_blockCommentStart)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_Set (*get_keywords)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              const char* (*get_lineComment)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_Set (*get_multiLineStringDelimiters)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_KBoolean (*get_nestedBlockComments)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_text_Regex (*get_numberPattern)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_List (*get_stringDelimiters)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_KBoolean (*get_stringsMaySpanLines)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_Set (*get_types)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_Set (*component1)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_KBoolean (*component10)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_Set (*component2)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              const char* (*component3)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              const char* (*component4)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              const char* (*component5)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_List (*component6)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_text_Regex (*component7)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_KBoolean (*component8)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_kotlin_collections_Set (*component9)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules (*copy)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz, libshared_kref_kotlin_collections_Set keywords, libshared_kref_kotlin_collections_Set types, const char* lineComment, const char* blockCommentStart, const char* blockCommentEnd, libshared_kref_kotlin_collections_List stringDelimiters, libshared_kref_kotlin_text_Regex numberPattern, libshared_KBoolean nestedBlockComments, libshared_kref_kotlin_collections_Set multiLineStringDelimiters, libshared_KBoolean stringsMaySpanLines);
              libshared_KBoolean (*equals)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz, libshared_kref_kotlin_Any other);
              libshared_KInt (*hashCode)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
              const char* (*toString)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightRules thiz);
            } HighlightRules;
            struct {
              libshared_KType* (*_type)(void);
              libshared_kref_zhiqiu_codeeditor_highlight_HighlightState (*HighlightState)(libshared_KInt commentDepth, const char* openString);
              libshared_KInt (*get_commentDepth)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
              libshared_KBoolean (*get_inBlockComment)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
              libshared_KBoolean (*get_isPlain)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
              const char* (*get_openString)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
              libshared_KInt (*component1)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
              const char* (*component2)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
              libshared_kref_zhiqiu_codeeditor_highlight_HighlightState (*copy)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz, libshared_KInt commentDepth, const char* openString);
              libshared_KBoolean (*equals)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz, libshared_kref_kotlin_Any other);
              libshared_KInt (*hashCode)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
              const char* (*toString)(libshared_kref_zhiqiu_codeeditor_highlight_HighlightState thiz);
            } HighlightState;
            struct {
              libshared_KType* (*_type)(void);
              libshared_kref_zhiqiu_codeeditor_highlight_HighlightState (*initial)(libshared_kref_zhiqiu_codeeditor_highlight_SyntaxHighlighter thiz);
              libshared_kref_kotlin_Pair (*tokenize)(libshared_kref_zhiqiu_codeeditor_highlight_SyntaxHighlighter thiz, const char* line, libshared_kref_zhiqiu_codeeditor_highlight_HighlightState prevState);
            } SyntaxHighlighter;
            struct {
              libshared_KType* (*_type)(void);
              libshared_kref_zhiqiu_codeeditor_highlight_Token (*Token)(libshared_KInt start, libshared_KInt end, libshared_kref_zhiqiu_codeeditor_highlight_TokenType type);
              libshared_KInt (*get_end)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
              libshared_KInt (*get_start)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
              libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get_type)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
              libshared_KInt (*component1)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
              libshared_KInt (*component2)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
              libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*component3)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
              libshared_kref_zhiqiu_codeeditor_highlight_Token (*copy)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz, libshared_KInt start, libshared_KInt end, libshared_kref_zhiqiu_codeeditor_highlight_TokenType type);
              libshared_KBoolean (*equals)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz, libshared_kref_kotlin_Any other);
              libshared_KInt (*hashCode)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
              const char* (*toString)(libshared_kref_zhiqiu_codeeditor_highlight_Token thiz);
            } Token;
            struct {
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Keyword. */
              } Keyword;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for String. */
              } String;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Comment. */
              } Comment;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Number. */
              } Number;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Type. */
              } Type;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Function. */
              } Function;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Parameter. */
              } Parameter;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Operator. */
              } Operator;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Punctuation. */
              } Punctuation;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Plain. */
              } Plain;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Annotation. */
              } Annotation;
              struct {
                libshared_kref_zhiqiu_codeeditor_highlight_TokenType (*get)(); /* enum entry for Error. */
              } Error;
              libshared_KType* (*_type)(void);
            } TokenType;
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightRules$stableprop_getter)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightState$stableprop_getter)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_RegexSyntaxHighlighter$stableprop_getter)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_Token$stableprop_getter)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightRules$stableprop_getter_)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightState$stableprop_getter_)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_RegexSyntaxHighlighter$stableprop_getter_)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_Token$stableprop_getter_)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightRules$stableprop_getter__)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightState$stableprop_getter__)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_RegexSyntaxHighlighter$stableprop_getter__)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_Token$stableprop_getter__)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightRules$stableprop_getter___)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_HighlightState$stableprop_getter___)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_RegexSyntaxHighlighter$stableprop_getter___)();
            libshared_KInt (*zhiqiu_codeeditor_highlight_Token$stableprop_getter___)();
          } highlight;
          struct {
            struct {
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_codeeditor_render_EditorTheme_Companion (*_instance)();
                libshared_kref_zhiqiu_codeeditor_render_EditorTheme (*get_Dark)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme_Companion thiz);
                libshared_kref_zhiqiu_codeeditor_render_EditorTheme (*get_Light)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme_Companion thiz);
                libshared_kref_zhiqiu_codeeditor_render_EditorTheme (*dark)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme_Companion thiz);
                libshared_kref_zhiqiu_codeeditor_render_EditorTheme (*light)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme_Companion thiz);
              } Companion;
              libshared_KType* (*_type)(void);
              libshared_kref_zhiqiu_codeeditor_render_EditorTheme (*EditorTheme)(libshared_KULong background, libshared_KULong foreground, libshared_KULong lineNumber, libshared_KULong lineNumberActive, libshared_KULong currentLineBackground, libshared_KULong selectionBackground, libshared_KULong findBackground, libshared_KULong findCurrentBackground, libshared_KULong keyword, libshared_KULong string, libshared_KULong comment, libshared_KULong number, libshared_KULong type, libshared_KULong function, libshared_KULong operator_, libshared_KULong punctuation, libshared_KULong annotation, libshared_KULong bracketGuide, libshared_KULong bracketGuideActive, libshared_KULong bracketMatchBackground, libshared_KULong bracketMatchBorder, libshared_KULong error, libshared_KULong parameter);
              libshared_KULong (*get_annotation)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_background)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_bracketGuide)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_bracketGuideActive)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_bracketMatchBackground)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_bracketMatchBorder)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_comment)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_currentLineBackground)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_error)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_findBackground)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_findCurrentBackground)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_foreground)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_function)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_keyword)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_lineNumber)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_lineNumberActive)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_number)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_operator)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_parameter)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_punctuation)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_selectionBackground)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_string)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*get_type)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component1)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component10)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component11)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component12)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component13)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component14)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component15)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component16)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component17)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component18)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component19)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component2)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component20)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component21)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component22)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component23)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component3)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component4)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component5)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component6)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component7)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component8)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_KULong (*component9)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              libshared_kref_zhiqiu_codeeditor_render_EditorTheme (*copy)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz, libshared_KULong background, libshared_KULong foreground, libshared_KULong lineNumber, libshared_KULong lineNumberActive, libshared_KULong currentLineBackground, libshared_KULong selectionBackground, libshared_KULong findBackground, libshared_KULong findCurrentBackground, libshared_KULong keyword, libshared_KULong string, libshared_KULong comment, libshared_KULong number, libshared_KULong type, libshared_KULong function, libshared_KULong operator_, libshared_KULong punctuation, libshared_KULong annotation, libshared_KULong bracketGuide, libshared_KULong bracketGuideActive, libshared_KULong bracketMatchBackground, libshared_KULong bracketMatchBorder, libshared_KULong error, libshared_KULong parameter);
              libshared_KBoolean (*equals)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz, libshared_kref_kotlin_Any other);
              libshared_KInt (*hashCode)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
              const char* (*toString)(libshared_kref_zhiqiu_codeeditor_render_EditorTheme thiz);
            } EditorTheme;
            libshared_KInt (*zhiqiu_codeeditor_render_EditorTheme$stableprop_getter)();
          } render;
          const char* (*get_displayName)(libshared_kref_zhiqiu_codeeditor_EditorLanguage thiz);
        } codeeditor;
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
