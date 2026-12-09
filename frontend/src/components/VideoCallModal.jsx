import React, { useEffect, useRef, useState } from 'react';
import { Video, ExternalLink, X, AlertTriangle, ShieldCheck } from 'lucide-react';

export default function VideoCallModal({ joinInfo, onClose }) {
  const containerRef = useRef(null);
  const apiRef = useRef(null);
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;
  const [embedError, setEmbedError] = useState(null);
  const [loadingEmbed, setLoadingEmbed] = useState(true);

  useEffect(() => {
    if (!joinInfo) return;
    let cancelled = false;

    const loadJitsi = () => {
      if (window.JitsiMeetExternalAPI) {
        initMeet();
        return;
      }
      const script = document.createElement('script');
      script.src = `https://${joinInfo.domain}/external_api.js`;
      script.async = true;
      script.onload = () => {
        if (!cancelled) initMeet();
      };
      script.onerror = () => {
        if (!cancelled) {
          setLoadingEmbed(false);
          setEmbedError('Embedded video player could not be loaded (network or browser restriction). Use the direct meeting link below.');
        }
      };
      document.body.appendChild(script);
    };

    const initMeet = () => {
      try {
        if (!containerRef.current) return;
        containerRef.current.innerHTML = '';
        const jitsiApi = new window.JitsiMeetExternalAPI(joinInfo.domain, {
          roomName: joinInfo.roomName,
          parentNode: containerRef.current,
          width: '100%',
          height: '100%',
          userInfo: {
            displayName: joinInfo.displayName,
            email: joinInfo.email,
          },
          configOverwrite: {
            startWithAudioMuted: false,
            startWithVideoMuted: false,
            prejoinPageEnabled: true,
            disableDeepLinking: true,
          },
          interfaceConfigOverwrite: {
            SHOW_JITSI_WATERMARK: false,
            TOOLBAR_BUTTONS: [
              'microphone', 'camera', 'desktop', 'fullscreen',
              'fodeviceselection', 'hangup', 'chat', 'raisehand',
              'videoquality', 'tileview', 'settings'
            ],
          },
        });
        apiRef.current = jitsiApi;
        setLoadingEmbed(false);

        jitsiApi.addEventListener('videoConferenceLeft', () => {
          onCloseRef.current?.();
        });
        jitsiApi.addEventListener('cameraError', (err) => {
          setEmbedError('Camera permission or device error: ' + (err?.message || 'Please check browser permissions.'));
        });
        jitsiApi.addEventListener('micError', (err) => {
          setEmbedError('Microphone permission or device error: ' + (err?.message || 'Please check browser permissions.'));
        });
      } catch (err) {
        setLoadingEmbed(false);
        setEmbedError('Failed to initialize embedded video room: ' + err.message);
      }
    };

    loadJitsi();

    return () => {
      cancelled = true;
      if (apiRef.current) {
        try {
          apiRef.current.dispose();
        } catch (_) {}
      }
    };
  }, [joinInfo?.roomName]);

  if (!joinInfo) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-2 sm:p-4 bg-black/85 backdrop-blur-sm">
      <div className="bg-slate-950 border border-slate-800 w-full max-w-5xl h-[85vh] rounded-3xl overflow-hidden flex flex-col shadow-2xl">
        {/* Top Bar */}
        <div className="flex items-center justify-between px-5 py-3 bg-slate-900 border-b border-slate-800">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded-xl bg-indigo-600 text-white flex items-center justify-center">
              <Video className="w-4 h-4" />
            </div>
            <div>
              <h3 className="text-sm font-bold text-white flex items-center gap-2">
                {joinInfo.skillName} — Live Mentorship Room
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-emerald-500/20 text-emerald-300 border border-emerald-500/30 font-semibold flex items-center gap-1">
                  <ShieldCheck className="w-3 h-3" /> {joinInfo.role}
                </span>
              </h3>
              <p className="text-[11px] text-slate-400 font-mono">Room: {joinInfo.roomName}</p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <a
              href={joinInfo.externalUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="px-3 py-1.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-semibold flex items-center gap-1.5 transition-colors"
            >
              <ExternalLink className="w-3.5 h-3.5" /> Open in New Tab
            </a>
            <button
              onClick={onClose}
              className="px-3 py-1.5 rounded-xl bg-red-600 hover:bg-red-500 text-white text-xs font-bold flex items-center gap-1 transition-colors"
            >
              <X className="w-3.5 h-3.5" /> Leave
            </button>
          </div>
        </div>

        {/* Warning / Fallback Banner if needed */}
        {embedError && (
          <div className="px-5 py-3 bg-amber-950/60 border-b border-amber-500/30 text-amber-200 text-xs flex items-center justify-between gap-4">
            <div className="flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 flex-shrink-0 text-amber-400" />
              <span>{embedError}</span>
            </div>
            <a
              href={joinInfo.externalUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="px-3 py-1 rounded-lg bg-amber-500 text-slate-950 font-bold whitespace-nowrap"
            >
              Launch External Room
            </a>
          </div>
        )}

        {/* Jitsi Container */}
        <div className="relative flex-1 bg-slate-950">
          {loadingEmbed && !embedError && (
            <div className="absolute inset-0 flex flex-col items-center justify-center text-slate-400 text-xs gap-2">
              <div className="w-8 h-8 border-2 border-indigo-500 border-t-transparent rounded-full animate-spin" />
              <span>Connecting to secure video room...</span>
            </div>
          )}
          <div ref={containerRef} className="w-full h-full" />
        </div>
      </div>
    </div>
  );
}
