# Daftar Library

## Android (build di `android/app/build.gradle.kts`)

### Plugin
| Plugin | Versi |
|---|---|
| com.android.application (AGP) | 9.2.0 |
| com.google.devtools.ksp | 2.2.10-2.0.2 |
| org.jetbrains.kotlin.plugin.compose | 2.2.10 |
| Gradle | 9.6.0 |

### Compose (BOM 2025.10.00)
| Library | Versi |
|---|---|
| androidx.compose.ui:ui | BOM |
| androidx.compose.ui:ui-graphics | BOM |
| androidx.compose.ui:ui-tooling-preview | BOM |
| androidx.compose.material3:material3 | BOM |
| androidx.compose.material:material-icons-extended | BOM |
| androidx.compose.ui:ui-tooling (debug) | BOM |

### AndroidX
| Library | Versi |
|---|---|
| androidx.core:core-ktx | 1.15.0 |
| androidx.activity:activity-compose | 1.10.0 |
| androidx.lifecycle:lifecycle-runtime-ktx | 2.8.7 |
| androidx.lifecycle:lifecycle-viewmodel-compose | 2.8.7 |
| androidx.navigation:navigation-compose | 2.9.0 |

### Database
| Library | Versi |
|---|---|
| androidx.room:room-runtime | 2.7.0 |
| androidx.room:room-ktx | 2.7.0 |
| androidx.room:room-compiler (KSP) | 2.7.0 |

### Penyimpanan
| Library | Versi |
|---|---|
| androidx.datastore:datastore-preferences | 1.1.1 |
| androidx.documentfile:documentfile | 1.0.1 |

### Kamera (terdaftar, belum dipakai)
| Library | Versi |
|---|---|
| androidx.camera:camera-core | 1.4.0 |
| androidx.camera:camera-camera2 | 1.4.0 |
| androidx.camera:camera-lifecycle | 1.4.0 |
| androidx.camera:camera-view | 1.4.0 |

### Lain
| Library | Versi |
|---|---|
| io.coil-kt:coil-compose | 2.7.0 |
| org.jetbrains.kotlinx:kotlinx-coroutines-android | 1.9.0 |

### Stdlib/platform (tanpa dependency)
- Format Rupiah: `java.text.NumberFormat` + `Locale("id","ID")`
- Tanggal: `java.time.LocalDate`, `DateTimeFormatter`
- ZIP: `java.util.zip.ZipOutputStream` / `ZipInputStream`
- JSON: `org.json` (bawaan Android)
- Base64: `android.util.Base64`

---

Web app lama (Express + vanilla JS) sudah dihapus. Lihat `android/PROJECT.md`.
