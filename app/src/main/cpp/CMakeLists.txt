cmake_minimum_required(VERSION 3.22.1)
project(reelhome_androidx LANGUAGES C CXX)

# Build the two JNI implementations from the same AndroidX sources with DWARF.
add_subdirectory(androidx/graphics)
add_subdirectory(androidx/datastore)
target_compile_options(androidx.graphics.path PRIVATE
    -std=c++17 -fno-exceptions -fno-unwind-tables -fno-asynchronous-unwind-tables
    -fno-rtti -ffast-math -ffp-contract=fast -fvisibility-inlines-hidden
    -fvisibility=hidden -fomit-frame-pointer -ffunction-sections -fdata-sections)
target_link_options(androidx.graphics.path PRIVATE
    -Wl,--hash-style=both -Wl,--gc-sections -Wl,-Bsymbolic-functions -nostdlib++)
