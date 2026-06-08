$ErrorActionPreference = "Stop"

$Project = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$Source = Join-Path $env:TEMP "reaver-wps-fork-t6x\src"
$Pcap = Join-Path $Project "build\reaver-android\libpcap-1.10.5"
$PcapSo = Join-Path $Project "build\reaver-android\libpcap.so"
$Out = Join-Path $Project "build\reaver-android\t6x"
$Ndk = "C:\Users\samil\AppData\Local\Android\Sdk\ndk\29.0.14206865"
$Clang = Join-Path $Ndk "toolchains\llvm\prebuilt\windows-x86_64\bin\aarch64-linux-android23-clang.cmd"

if (-not (Test-Path $Source)) {
    throw "Missing source: $Source"
}
if (-not (Test-Path $Pcap)) {
    throw "Missing libpcap headers: $Pcap"
}
if (-not (Test-Path $PcapSo)) {
    throw "Missing Android libpcap.so: $PcapSo"
}

Remove-Item -LiteralPath $Out -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $Out | Out-Null

Copy-Item -Force (Join-Path $Source "lwe\wireless.21.h") (Join-Path $Source "lwe\wireless.h")
Set-Content -LiteralPath (Join-Path $Source "version.h") -Encoding ASCII -Value '#define R_VERSION "1.6.6-android-pixie"'
Set-Content -LiteralPath (Join-Path $Source "config.h") -Encoding ASCII -Value @'
#define PACKAGE_NAME "reaver"
#define PACKAGE_TARNAME "reaver"
#define PACKAGE_VERSION "1.6.6"
#define PACKAGE_STRING "reaver 1.6.6"
#define HAVE_LIBPCAP 1
#define HAVE_PCAP_H 1
#define HAVE_STDLIB_H 1
#define HAVE_STDINT_H 1
#define HAVE_STRING_H 1
#define HAVE_UNISTD_H 1
'@

$Sources = @(
    "globule.c", "init.c", "sigint.c", "iface.c", "sigalrm.c",
    "misc.c", "session.c", "send.c", "pins.c", "80211.c", "builder.c",
    "keys.c", "crc.c", "pixie.c", "version.c", "pcapfile.c",
    "exchange.c", "argsparser.c", "wpscrack.c", "wpsmon.c", "cracker.c", "main.c",
    "libwps/libwps.c",
    "wps/wps_attr_build.c", "wps/wps_attr_parse.c", "wps/wps_attr_process.c",
    "wps/wps.c", "wps/wps_common.c", "wps/wps_dev_attr.c", "wps/wps_enrollee.c",
    "wps/wps_registrar.c", "wps/wps_ufd.c",
    "utils/base64.c", "utils/common.c", "utils/ip_addr.c", "utils/radiotap.c",
    "utils/trace.c", "utils/uuid.c", "utils/wpa_debug.c", "utils/wpabuf.c",
    "utils/os_unix.c", "utils/vendor.c", "utils/eloop.c",
    "tls/asn1.c", "tls/bignum.c", "tls/pkcs1.c", "tls/pkcs5.c", "tls/pkcs8.c",
    "tls/rsa.c", "tls/tlsv1_client.c", "tls/tlsv1_client_read.c",
    "tls/tlsv1_client_write.c", "tls/tlsv1_common.c", "tls/tlsv1_cred.c",
    "tls/tlsv1_record.c", "tls/tlsv1_server.c", "tls/tlsv1_server_read.c",
    "tls/tlsv1_server_write.c", "tls/x509v3.c",
    "crypto/aes-cbc.c", "crypto/aes-ctr.c", "crypto/aes-eax.c",
    "crypto/aes-encblock.c", "crypto/aes-internal.c",
    "crypto/aes-internal-dec.c", "crypto/aes-internal-enc.c",
    "crypto/aes-omac1.c", "crypto/aes-unwrap.c", "crypto/aes-wrap.c",
    "crypto/des-internal.c", "crypto/dh_group5.c", "crypto/dh_groups.c",
    "crypto/md4-internal.c", "crypto/md5.c", "crypto/md5-internal.c",
    "crypto/milenage.c", "crypto/ms_funcs.c", "crypto/rc4.c",
    "crypto/sha1.c", "crypto/sha1-internal.c", "crypto/sha1-pbkdf2.c",
    "crypto/sha1-tlsprf.c", "crypto/sha1-tprf.c",
    "crypto/sha256.c", "crypto/sha256-internal.c",
    "crypto/crypto_internal.c", "crypto/crypto_internal-cipher.c",
    "crypto/crypto_internal-modexp.c", "crypto/crypto_internal-rsa.c",
    "crypto/tls_internal.c", "crypto/fips_prf_internal.c",
    "lwe/iwlib.c"
)

$CommonFlags = @(
    "-Wall",
    "-Wno-unused-variable",
    "-Wno-unused-function",
    "-Wno-pointer-sign",
    "-Wno-unused-but-set-variable",
    "-Wno-format",
    "-fPIC",
    "-DCONFIG_IPV6",
    "-DCONFIG_INTERNAL_LIBTOMMATH",
    "-DCONFIG_CRYPTO_INTERNAL",
    "-DCONFIG_TLS_INTERNAL_CLIENT",
    "-DCONFIG_TLS_INTERNAL_SERVER",
    "-I$Source",
    "-I$(Join-Path $Source 'libwps')",
    "-I$(Join-Path $Source 'lwe')",
    "-I$(Join-Path $Source 'utils')",
    "-I$Pcap"
)

$Objects = @()
foreach ($Relative in $Sources) {
    $Input = Join-Path $Source $Relative
    $ObjName = $Relative.Replace("/", "_").Replace("\", "_").Replace(".c", ".o")
    $Object = Join-Path $Out $ObjName
    & $Clang @CommonFlags -c $Input -o $Object
    if ($LASTEXITCODE -ne 0) {
        throw "compile failed: $Relative"
    }
    $Objects += $Object
}

$Binary = Join-Path $Out "reaver"
& $Clang @Objects $PcapSo -lm -o $Binary
if ($LASTEXITCODE -ne 0) {
    throw "link failed"
}

Copy-Item -Force $Binary (Join-Path $Project "assets\reaver")
Copy-Item -Force $Binary (Join-Path $Project "assets\reaver-wash")
Write-Host "Built: $Binary"
Write-Host "Installed asset: $(Join-Path $Project 'assets\reaver')"
