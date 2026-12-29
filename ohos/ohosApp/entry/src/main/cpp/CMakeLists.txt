cmake_minimum_required(VERSION 3.4.1)
project(kuikly_entry)

set(KUIKLY_ENTRY_ROOT_PATH ${CMAKE_CURRENT_SOURCE_DIR})
set(CMAKE_CXX_STANDARD 17)

if(EXISTS ${PACKAGE_FIND_FILE})
    include(${PACKAGE_FIND_FILE})
    find_package(render REQUIRED CONFIG)
else()
    message(FATAL_ERROR "PACKAGE_FIND_FILE not found. 请检查 CMake 构建环境")
endif()

set(SOURCE_SET
    napi_init.cpp
    fh_apk_napi.cpp
)

add_library(fh_apk_rs STATIC IMPORTED)
set_target_properties(fh_apk_rs PROPERTIES
    IMPORTED_LOCATION ${KUIKLY_ENTRY_ROOT_PATH}/thirdparty/fh_apk_rs/libfh_apk_rs.a)

add_library(kuikly_entry SHARED ${SOURCE_SET})
include_directories(${KUIKLY_ENTRY_ROOT_PATH} ${KUIKLY_ENTRY_ROOT_PATH}/include)

add_library(kuikly_render ALIAS render::kuikly)

add_library(kuikly_shared SHARED IMPORTED)
set_target_properties(kuikly_shared
    PROPERTIES
    IMPORTED_LOCATION ${KUIKLY_ENTRY_ROOT_PATH}/../../../libs/${OHOS_ARCH}/libshared.so)

target_link_libraries(kuikly_entry
    PUBLIC
    libace_napi.z.so
    libace_ndk.z.so
    hilog_ndk.z.so
    libnative_drawing.so
    libpixelmap.so
    libimage_source.so
    librawfile.z.so
    kuikly_render
    kuikly_shared
    fh_apk_rs
    libz.so
)
