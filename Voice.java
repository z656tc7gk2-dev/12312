package com.kristally.client;

import com.kristally.KristallyMod;
import com.kristally.entity.CrystalKind;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * Голоса кристаллов. Используются встроенные в компьютер синтезаторы речи:
 * Windows — System.Speech (голос «Ирина» и др.), macOS — say (Milena/Yuri),
 * Linux — espeak-ng. Ничего скачивать не нужно.
 */
public final class Voice {
    private static Process current;

    private Voice() {
    }

    /** Настройки голоса для каждого персонажа. */
    private record Params(boolean female, int sapiRate, int pitchPercent, int macRate, int espeakPitch, int espeakSpeed) {
    }

    private static Params paramsFor(CrystalKind kind) {
        Params p = switch (kind.role) {
            case LIGHT -> new Params(false, 2, 25, 210, 70, 185);   // Лучик — бодрый и звонкий
            case GUARD -> new Params(false, 0, -5, 180, 40, 165);   // Лазур — уверенный
            case HEAL -> new Params(true, 1, 35, 195, 85, 175);     // Роза — нежный высокий
            case EVIL -> new Params(false, -3, -45, 140, 5, 130);   // Багрец — низкий и медленный
        };
        if (kind.big) {
            // Большие — ниже и медленнее
            p = new Params(p.female(), p.sapiRate() - 1, p.pitchPercent() - 20, p.macRate() - 25,
                    Math.max(0, p.espeakPitch() - 20), p.espeakSpeed() - 20);
        }
        return p;
    }

    public static void speak(CrystalKind kind, String text) {
        if (!ClientConfig.voice || text == null || text.isBlank()) {
            return;
        }
        String clean = text.replaceAll("[*_#`~\\[\\]<>]", " ").trim();
        Thread t = new Thread(() -> run(kind, clean), "kristally-voice");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized void stop() {
        if (current != null && current.isAlive()) {
            current.destroy();
        }
        current = null;
    }

    private static void run(CrystalKind kind, String text) {
        Params p = paramsFor(kind);
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<String> cmd = new ArrayList<>();
        if (os.contains("win")) {
            cmd.add("powershell");
            cmd.add("-NoProfile");
            cmd.add("-NonInteractive");
            cmd.add("-ExecutionPolicy");
            cmd.add("Bypass");
            cmd.add("-EncodedCommand");
            cmd.add(encodePowerShell(windowsScript(text, p)));
        } else if (os.contains("mac")) {
            cmd.add("say");
            cmd.add("-v");
            cmd.add(p.female() ? "Milena" : "Yuri");
            cmd.add("-r");
            cmd.add(String.valueOf(p.macRate()));
            cmd.add(text);
        } else {
            cmd.add("espeak-ng");
            cmd.add("-v");
            cmd.add(p.female() ? "ru+f3" : "ru");
            cmd.add("-p");
            cmd.add(String.valueOf(p.espeakPitch()));
            cmd.add("-s");
            cmd.add(String.valueOf(p.espeakSpeed()));
            cmd.add(text);
        }
        try {
            Process process;
            synchronized (Voice.class) {
                stop();
                process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
                current = process;
            }
            process.getInputStream().readAllBytes();
            process.waitFor();
        } catch (Exception e) {
            KristallyMod.LOGGER.warn("Голос недоступен: {}", e.getMessage());
        }
    }

    private static String windowsScript(String text, Params p) {
        String b64 = Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
        String pitch = (p.pitchPercent() >= 0 ? "+" : "") + p.pitchPercent() + "%";
        return "$t=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('" + b64 + "'));"
                + "Add-Type -AssemblyName System.Speech;"
                + "$s=New-Object System.Speech.Synthesis.SpeechSynthesizer;"
                + "$ru=@($s.GetInstalledVoices()|Where-Object{$_.Enabled -and $_.VoiceInfo.Culture.Name -like 'ru*'});"
                + "$pick=$ru|Where-Object{$_.VoiceInfo.Gender -eq '" + (p.female() ? "Female" : "Male") + "'}|Select-Object -First 1;"
                + "if(-not $pick){$pick=$ru|Select-Object -First 1};"
                + "$lang='ru-RU';"
                + "if($pick){$s.SelectVoice($pick.VoiceInfo.Name);$lang=$pick.VoiceInfo.Culture.Name};"
                + "$s.Rate=" + p.sapiRate() + ";"
                + "$x=[Security.SecurityElement]::Escape($t);"
                + "$ssml=\"<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='$lang'>"
                + "<prosody pitch='" + pitch + "'>$x</prosody></speak>\";"
                + "try{$s.SpeakSsml($ssml)}catch{$s.Speak($t)}";
    }

    private static String encodePowerShell(String script) {
        return Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
    }
}
