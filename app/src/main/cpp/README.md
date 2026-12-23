# AndroidX JNI sources

AndroidX Graphics Path 1.0.1 and DataStore Core Android 1.1.1 distribute pre-stripped binaries.
The directories in androidx/ are the unmodified native source trees (including upstream CMake files)
from https://github.com/androidx/androidx/tree/794e3806700833665f48f56f7dd3581642a6057f

- graphics/graphics-path/src/main/cpp → androidx/graphics
- datastore/datastore-core/src/androidMain/cpp → androidx/datastore

Apache 2.0 license in androidx/LICENSE.txt. Retain all original notices. When changing either
dependency, check JNI compatibility, update the source pin and release check together. The app
uses its own CMake outputs ahead of prebuilt AAR copies. The build checks ELF build IDs for every ABI.
Never reuse one version's symbols with another build unless every library matches.
