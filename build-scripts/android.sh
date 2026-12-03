#!/bin/bash

set -e

DIR="$( cd -P "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

SRC_DIR=${DIR}/..

ANDROID_LIBRARY_JNILIBS_DIR=${SRC_DIR}/library/src/main/jniLibs
ANDROID_LIBRARY_JAVA_FOLDER=${SRC_DIR}/library/src/main/java/com/nabto/edge/client
ANDROID_LIBRARY_CONSUMER_RULES=${SRC_DIR}/library/jni-consumer-rules.pro


function build_android_libraries {
    cd ${SRC_DIR}
    ./gradlew :library:build --rerun-tasks
    ./gradlew :library-ktx:build --rerun-tasks
    ./gradlew :iam-util:build --rerun-tasks
    ./gradlew :iam-util-ktx:build --rerun-tasks

    ./gradlew :library:assembleAndroidTest --rerun-tasks
    ./gradlew :library-ktx:assembleAndroidTest --rerun-tasks
    ./gradlew :iam-util:assembleAndroidTest --rerun-tasks
    ./gradlew :iam-util-ktx:assembleAndroidTest --rerun-tasks
    ./gradlew :manual-tests:assembleAndroidTest --rerun-tasks
}

function build_sdk_target {
    # The SDK build script uses CMake presets which are resolved relative to the working directory
    (cd ${SRC_DIR}/nabto-client-sdk && ./build-scripts/android.sh $1)
}

function build_native_libraries {
    # build native libraries

    remove_existing_java_and_jni_files

    build_sdk_target android-arm64-v8a
    build_sdk_target android-armeabi-v7a
    build_sdk_target android-x86_64
    build_sdk_target android-x86
    copy_native_libs_to_android_library
}

function build_native_one_abi {
    # Build native libraries for a single ABI. Used by CI matrix jobs that build each ABI
    # in parallel, then download the per-ABI artifacts and call build_android_no_native.
    local abi=$1
    if [ -z "${abi}" ]; then
        echo "build_native_one_abi: ABI argument required (arm64-v8a, armeabi-v7a, x86, x86_64)"
        exit 1
    fi
    build_sdk_target android-${abi}
}

function build_android_no_native {
    # Counterpart to build_native_one_abi. Assumes native artifacts already exist in
    # nabto-client-sdk/artifacts/android-<abi>/ (typically downloaded from parallel ABI jobs).
    copy_native_libs_to_android_library
    build_android_libraries
    run_unit_tests
    echo "finding built apks (jenkins help)"
    find ${SRC_DIR} -iname "*.apk"
    echo "finding built aars (jenkins help)"
    find ${SRC_DIR} -iname "*.aar"
}

function build_native_libraries_dev {
    # Only build for the two most used simulators and devices

    remove_existing_java_and_jni_files

    build_sdk_target android-arm64-v8a
    build_sdk_target android-x86_64
    copy_native_libs_to_android_library
}

function remove_existing_java_and_jni_files {
    # remove existing jni and java files such that we do not falsely believe
    # that a native library build succeded.
    ABIS="arm64-v8a armeabi-v7a x86 x86_64"
    for A in ${ABIS}; do
        rm -f ${ANDROID_LIBRARY_JNILIBS_DIR}/${A}/libnabto_client_jni.so
        rm -f ${ANDROID_LIBRARY_JNILIBS_DIR}/${A}/libnabto_client_jni_c.so
    done;

    rm -rf ${ANDROID_LIBRARY_JAVA_FOLDER}/swig
    rm -rf ${ANDROID_LIBRARY_JAVA_FOLDER}/jni
    rm -f ${ANDROID_LIBRARY_CONSUMER_RULES}
}

function copy_native_libs_to_android_library {
    # Copy libnabto_client_jni_c.so files to library/src/main/jniLibs/<ANDROID_ABI>/libnabto_client_jni_c.so

    JNILIBS_DIR=${SRC_DIR}/library/src/main/jniLibs

    #find ${JNILIBS_DIR} -iname "libnabto_client_jni.so" | xargs rm

    ABIS="arm64-v8a armeabi-v7a x86 x86_64"
    for ANDROID_ABI in ${ABIS}; do
        ABI_ARTIFACTS=${SRC_DIR}/nabto-client-sdk/artifacts/android-${ANDROID_ABI}
        OUTPUT_DIR=${JNILIBS_DIR}/${ANDROID_ABI}

        JNI_LIB_FILE=${ABI_ARTIFACTS}/lib/libnabto_client_jni_c.so
        if [ -f ${JNI_LIB_FILE} ]; then
            mkdir -p ${OUTPUT_DIR}
            echo "Copying ${JNI_LIB_FILE} to ${OUTPUT_DIR}"
            cp ${JNI_LIB_FILE} ${OUTPUT_DIR}
        else
            echo "${JNI_LIB_FILE} not found, skipping architecture ${ANDROID_ABI}"
        fi
    done;

    # Copy the java binding and its consumer proguard rules from one of the android architecture builds

    JAVA_FOLDER=${SRC_DIR}/library/src/main/java/com/nabto/edge/client
    mkdir -p ${JAVA_FOLDER}

    JNI_JAVA_ARTIFACTS=${SRC_DIR}/nabto-client-sdk/artifacts/android-arm64-v8a/java
    JNI_JAVA_SOURCE_DIR=${JNI_JAVA_ARTIFACTS}/com/nabto/edge/client/jni
    if [ -d ${JNI_JAVA_SOURCE_DIR} ]; then
        echo "Copying JNI Java binding source from ${JNI_JAVA_SOURCE_DIR} to ${JAVA_FOLDER}"
        cp -r ${JNI_JAVA_SOURCE_DIR} ${JAVA_FOLDER}
        cp ${JNI_JAVA_ARTIFACTS}/consumer-rules.pro ${ANDROID_LIBRARY_CONSUMER_RULES}
    else
        echo "Cannot find JNI Java binding source"
    fi
}



function deploy {
    cd ${SRC_DIR}
    ./gradlew publish
    ./gradlew jreleaserDeploy
}

function run_unit_tests {
    ./gradlew test
}

function all {
    build_native_libraries
    build_android_libraries
    run_unit_tests
    echo "finding built apks (jenkins help)"
    find ${SRC_DIR} -iname "*.apk"
    echo "finding built aars (jenkins help)"
    find ${SRC_DIR} -iname "*.aar"
}

function help {
    echo "unknown command $0 $@"
}

function test {
    echo "Testing library against a set of standard devices"
    ./gradlew library:phonesDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.notAnnotation=com.nabto.edge.client.ComplexTest
}

case $1 in
    "")
        all
        ;;
    "build_android_libraries")
        build_android_libraries
        ;;
    "deploy")
        deploy
        ;;
    "test")
        test
        ;;
    "build_native_libraries_dev")
        build_native_libraries_dev
        ;;
    "build_native_libraries")
        build_native_libraries
        ;;
    "build_native_one_abi")
        build_native_one_abi $2
        ;;
    "build_android_no_native")
        build_android_no_native
        ;;
    *)
        help $@
        ;;
esac
