{ pkgs ? import <nixpkgs> { config.android_sdk.accept_license = true; } }:

with pkgs;

let
  androidComposition = androidenv.composeAndroidPackages {
    cmdLineToolsVersion = "8.0";
    toolsVersion = "26.1.1";
    platformToolsVersion = "35.0.1";
    buildToolsVersions = [ "34.0.0" ];
    includeEmulator = false;
    platformVersions = [ "34" ];
    includeSources = false;
    includeSystemImages = false;
    abiVersions = [ "arm64-v8a" ];
    useGoogleAPIs = false;
    useGoogleTVAddOns = false;
    includeExtras = [
      "extras;google;gcm"
    ];
  };

  androidSdk = androidComposition.androidsdk;

in
mkShell {
  buildInputs = [
    jdk17
    androidSdk
    gradle
  ];

  ANDROID_SDK_ROOT = "${androidSdk}/libexec/android-sdk";
  ANDROID_HOME = "${androidSdk}/libexec/android-sdk";

  shellHook = ''
    echo "sdk.dir=${androidSdk}/libexec/android-sdk" > local.properties

    # SBB API Keys: set these environment variables before entering the shell
    # export SBB_CLIENT_ID="your-client-id"
    # export SBB_SECRET_KEY="your-secret-key"
    if [ -n "$SBB_CLIENT_ID" ] && [ -n "$SBB_SECRET_KEY" ]; then
      echo "sbb.clientId=$SBB_CLIENT_ID" >> local.properties
      echo "sbb.secretKey=$SBB_SECRET_KEY" >> local.properties
      echo "SBB API Keys configured from environment."
    else
      echo "WARNING: SBB_CLIENT_ID and SBB_SECRET_KEY not set!"
      echo "Set them as environment variables before building."
      echo "  export SBB_CLIENT_ID=\"your-client-id\""
      echo "  export SBB_SECRET_KEY=\"your-secret-key\""
    fi
  '';
}
