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
} libshared_kref_zhiqiu_app_fileharbor_ohos_FileHarborHomePager;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_Function1;
typedef struct {
  libshared_KNativePtr pinned;
} libshared_kref_kotlin_ByteArray;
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
              struct {
                libshared_KType* (*_type)(void);
                libshared_kref_zhiqiu_app_fileharbor_ohos_FileHarborHomePager (*FileHarborHomePager)();
                libshared_kref_kotlin_Function1 (*body)(libshared_kref_zhiqiu_app_fileharbor_ohos_FileHarborHomePager thiz);
              } FileHarborHomePager;
            } ohos;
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
