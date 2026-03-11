cmake_minimum_required(VERSION 3.22.1)
project("llama-jni")

# Enable Vulkan
#option(LLAMA_VULKAN "Enable Vulkan acceleration" ON)
option(LLAMA_VULKAN "Enable Vulkan acceleration" OFF)

# ARM CPU optimizations
# ARM CPU optimizations
if(ANDROID_ABI STREQUAL "arm64-v8a")
    add_definitions(-DGGML_USE_NEON)
    add_definitions(-DLLAMA_ENABLE_RUNTIME_CPU_DETECTION)
    
    # Enhanced optimization flags targeting ARMv8.2+ with fallbacks
    set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -O3 -fno-finite-math-only -march=armv8.2-a+fp16+simd -ftree-vectorize")
    set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -O3 -fno-finite-math-only -march=armv8.2-a+fp16+simd -ftree-vectorize")
elseif(ANDROID_ABI MATCHES "x86_64|x86")
    add_definitions(
        -DGGML_USE_SSE3
        -DGGML_USE_SSE4_1
    )
    set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -O3 -msse4.1 -msse3")
    set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -O3 -msse4.1 -msse3")
endif()

# Add llama.cpp subdirectory
add_subdirectory(${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp ${CMAKE_CURRENT_BINARY_DIR}/llama.cpp)

# Creates the native library
add_library(llama-jni SHARED
    llama-jni.cpp)

target_include_directories(llama-jni PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp
    ${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp/common
    ${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp/ggml
)

# Find Vulkan package
find_package(Vulkan REQUIRED)
if(Vulkan_FOUND)
    message(STATUS "Found Vulkan: ${Vulkan_VERSION}")
    target_include_directories(llama-jni PRIVATE ${Vulkan_INCLUDE_DIRS})
    target_link_libraries(llama-jni PRIVATE ${Vulkan_LIBRARIES} vulkan)
    target_compile_definitions(llama-jni PRIVATE 
        GGML_USE_VULKAN
        VK_USE_PLATFORM_ANDROID_KHR
    )
else()
    message(WARNING "Vulkan not found. GPU acceleration will be disabled.")
endif()

# Set up OpenMP (updated to not link system libomp.so)
find_package(OpenMP REQUIRED)
if(OpenMP_FOUND)
    message(STATUS "Found OpenMP: ${OpenMP_CXX_FLAGS}")
    set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} ${OpenMP_C_FLAGS}")
    set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} ${OpenMP_CXX_FLAGS}")
    # We do NOT link the OpenMP library here because libomp.so is provided in jniLibs
else()
    message(FATAL_ERROR "OpenMP not found. Required for parallelization.")
endif()

# Set compiler flags
target_compile_options(llama-jni PRIVATE 
    -fPIC 
    -pthread
    -O3
    -fno-finite-math-only
)

# Link libraries
target_link_libraries(llama-jni
    PRIVATE
    ggml
    llama
    common
    android
    log
)

# OpenMP flags
target_compile_options(llama-jni PRIVATE -fopenmp)
target_link_options(llama-jni PRIVATE -fopenmp)

set_target_properties(llama-jni PROPERTIES
    CXX_STANDARD 17
    POSITION_INDEPENDENT_CODE ON
)

install(TARGETS llama-jni
    LIBRARY DESTINATION ${CMAKE_LIBRARY_OUTPUT_DIRECTORY}
    RUNTIME DESTINATION ${CMAKE_LIBRARY_OUTPUT_DIRECTORY}
)
