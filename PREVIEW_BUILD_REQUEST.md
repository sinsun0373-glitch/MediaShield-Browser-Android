# v11.6 separate playback trial

Build the arm64 preview variant as MediaShield 재생 테스트 with applicationId com.example.privacymediabrowser.preview. This is a separately installed trial, using a temporary test signature. Never replace or regenerate the original personal signing identity. Download should be offered only with clear test results and any unresolved limitations. No Play Protect approval is claimed.

Revision 2: reload after explicit playback permission; preserve the production page callbacks in real-video fixture tests; confirm audible autoplay is blocked on the next page.

Revision 3 (2026-12-03): close the reload-only autoplay window immediately at page completion and before accepted main-frame navigation; verify next-document autoplay remains blocked. Gecko fixture waits for painted controls before real pointer input.
