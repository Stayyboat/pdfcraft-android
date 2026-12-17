# Third-party software notice

PDF Pro integrates the Android source of **PDF Toolkit** from
https://github.com/Karna14314/Pdf_Tools at upstream commit
`eb492c571939736a0d3d1aa3e4e34163057b9fb1`.

The upstream project is licensed under Apache License 2.0. Its source is retained
unchanged as a Git submodule at `third_party/Pdf_Tools`; the full license and
copyright notice are included in the submodule and copied into the integrated
module's assets as `PDF-Toolkit-APACHE-2.0.txt`.

PDF Pro uses the upstream open-source source set (Tesseract OCR; no Play Store
ML Kit or Google Play review dependencies). PDF Pro's own Rust-based reader
remains the primary app experience.
