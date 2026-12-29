cmake_minimum_required(VERSION 3.22.1)
project(rotwnative LANGUAGES CXX)

add_library(rotwnative SHARED
    native_engine.cpp
)

target_compile_options(rotwnative PRIVATE
    -std=c++17
    -O2
    -fvisibility=hidden
    -Wall
    -Wextra
)

find_library(log-lib log)
find_library(gles3-lib GLESv3)
find_library(egl-lib EGL)
find_library(android-lib android)

target_link_libraries(rotwnative
    ${log-lib}
    ${gles3-lib}
    ${egl-lib}
    ${android-lib}
)
