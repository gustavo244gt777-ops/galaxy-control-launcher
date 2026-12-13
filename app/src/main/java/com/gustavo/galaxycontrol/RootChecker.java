package com.gustavo.galaxycontrol;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Diagnostico de root/compatibilidade — SOMENTE LEITURA.
 *
 * Este app NÃO faz root, NÃO desbloqueia bootloader, NÃO bypassa
 * Knox/Verified Boot e NÃO contem exploit. O único comando "ativo" e o
 * teste opcional `su -c id`, executado apenas quando o usuario toca no
 * botão "Testar su": se já existir root instalado e autorizado, ele
 * responde uid=0; caso contrário, falha. Nada é modificado.
 */
public final class RootChecker {

    private RootChecker() {
    }

    private static final String[] SU_PATHS = {
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/system/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/data/local/su",
            "/vendor/bin/su"
    };

    /** Le uma system property via getprop. Retorna "" se vazia/erro. */
    public static String getProp(String key) {
        Process process = null;
        try {
            process = new ProcessBuilder("/system/bin/getprop", key)
                    .redirectErrorStream(true)
                    .start();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), "UTF-8"));
            String line = reader.readLine();
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
            return line == null ? "" : line.trim();
        } catch (Exception e) {
            if (process != null) {
                process.destroyForcibly();
            }
            return "";
        }
    }

    public static boolean isPackageInstalled(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static String findSuBinary() {
        for (String path : SU_PATHS) {
            try {
                if (new File(path).exists()) {
                    return path;
                }
            } catch (Exception ignored) {
                // caminho inacessivel sem root: ignora
            }
        }
        return null;
    }

    /** Extrai "major.minor" do kernel (os.version). Ex.: "4.19". Null se não der. */
    public static int[] kernelMajorMinor() {
        String version = System.getProperty("os.version", "");
        Matcher m = Pattern.compile("^(\\d+)\\.(\\d+)").matcher(version);
        if (m.find()) {
            return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
        }
        return null;
    }

    public static boolean kernelAtLeast(int[] kernel, int major, int minor) {
        if (kernel == null) {
            return false;
        }
        if (kernel[0] != major) {
            return kernel[0] > major;
        }
        return kernel[1] >= minor;
    }

    private static String shown(String value) {
        return (value == null || value.length() == 0) ? "(não informado)" : value;
    }

    private static String yesNo(boolean value) {
        return value ? "SIM" : "não";
    }

    /**
     * Texto completo do diagnóstico + rota realista.
     * Chamado em thread de fundo (getprop e IPC).
     */
    public static String buildReport(Context context) {
        String flashLocked = getProp("ro.boot.flash.locked");
        String vbmetaState = getProp("ro.boot.vbmeta.device_state");
        String warrantyBit = getProp("ro.boot.warranty_bit");
        String verifiedBoot = getProp("ro.boot.verifiedbootstate");
        String oemUnlockAllowed = getProp("sys.oem_unlock_allowed");
        String oemUnlockSupported = getProp("ro.oem_unlock_supported");

        boolean magisk = isPackageInstalled(context, "com.topjohnwu.magisk");
        boolean kernelsu = isPackageInstalled(context, "me.weishu.kernelsu");
        boolean apatch = isPackageInstalled(context, "me.bmax.apatch");
        boolean shizuku = isPackageInstalled(context, "moe.shizuku.privileged.api");
        String suPath = findSuBinary();
        int[] kernel = kernelMajorMinor();
        String kernelText = System.getProperty("os.version", "(desconhecido)");

        StringBuilder sb = new StringBuilder();
        sb.append("BOOTLOADER / KNOX\n");
        sb.append("ro.boot.flash.locked = ").append(shown(flashLocked));
        if ("1".equals(flashLocked)) {
            sb.append("  -> bootloader BLOQUEADO");
        } else if ("0".equals(flashLocked)) {
            sb.append("  -> bootloader DESBLOQUEADO");
        }
        sb.append('\n');
        sb.append("ro.boot.vbmeta.device_state = ").append(shown(vbmetaState)).append('\n');
        sb.append("ro.boot.verifiedbootstate = ").append(shown(verifiedBoot)).append('\n');
        sb.append("ro.boot.warranty_bit = ").append(shown(warrantyBit));
        if ("0".equals(warrantyBit)) {
            sb.append("  -> Knox 0x0 (intacto)");
        } else if ("1".equals(warrantyBit)) {
            sb.append("  -> Knox 0x1 (violado, PERMANENTE)");
        }
        sb.append('\n');
        sb.append("sys.oem_unlock_allowed = ").append(shown(oemUnlockAllowed)).append('\n');
        sb.append("ro.oem_unlock_supported = ").append(shown(oemUnlockSupported)).append('\n');
        sb.append("(confirme em Opções do desenvolvedor > Desbloqueio OEM; ")
                .append("o valor acima sozinho não prova se o modelo permite)\n\n");

        sb.append("ROOT / GERENCIADORES DETECTADOS\n");
        sb.append("Binário su: ").append(suPath == null ? "não encontrado" : suPath).append('\n');
        sb.append("Magisk (com.topjohnwu.magisk): ").append(yesNo(magisk)).append('\n');
        sb.append("KernelSU (me.weishu.kernelsu): ").append(yesNo(kernelsu)).append('\n');
        sb.append("APatch (me.bmax.apatch): ").append(yesNo(apatch)).append('\n');
        sb.append("Shizuku (moe.shizuku.privileged.api): ").append(yesNo(shizuku))
                .append("  (Shizuku não e root: e acesso via ADB/wireless debugging)\n");
        sb.append("Presença de app/gerenciador NÃO prova root ativo. ")
                .append("Use o botão \"Testar su\".\n\n");

        sb.append("KERNEL E ROTA REALISTA\n");
        sb.append("Kernel: ").append(kernelText).append('\n');
        if (kernel == null) {
            sb.append("Não foi possível identificar a versão do kernel.\n");
        } else if (!kernelAtLeast(kernel, 5, 10)) {
            sb.append("Kernel ").append(kernel[0]).append('.').append(kernel[1])
                    .append(" = pre-GKI/non-GKI (caso do Galaxy S20 FE, kernel 4.19).\n");
            sb.append("KernelSU OFICIAL: NÃO suportado neste aparelho ")
                    .append("(o oficial é para kernels GKI 5.10+).\n");
            sb.append("Rotas reais, se o bootloader for desbloqueavel:\n");
            sb.append("  1) Magisk via firmware AP patcheado (método clássico Samsung);\n");
            sb.append("  2) kernel custom compilado para este modelo com KernelSU ")
                    .append("integrado (depende de existir/manter esse kernel).\n");
            sb.append("Nenhuma das duas e feita por este app, e nenhuma dispensa ")
                    .append("desbloquear o bootloader.\n");
        } else {
            sb.append("Kernel ").append(kernel[0]).append('.').append(kernel[1])
                    .append(" >= 5.10: pode ser GKI.\n");
            sb.append("KernelSU oficial e POSSIVEL somente se o kernel for GKI ")
                    .append("compatível E o bootloader for desbloqueavel. ")
                    .append("A versão sozinha não garante GKI.\n");
            sb.append("Magisk via AP patcheado continua sendo rota alternativa ")
                    .append("em Samsung desbloqueavel.\n");
        }
        sb.append('\n');
        sb.append("SE NÃO HOUVER DESBLOQUEIO OEM (opção ausente/cinza, modelo de ")
                .append("operadora travado etc.): não existe root por método normal. ")
                .append("Não ha app/launcher que contorne isso sem exploit. ")
                .append("Nesse caso, use o controle sem root (Acessibilidade/Shizuku) ")
                .append("deste app.\n\n");

        sb.append("AVISOS ANTES DE QUALQUER ROOT (fora deste app)\n");
        sb.append("- Desbloquear o bootloader APAGA TODOS os dados do aparelho.\n");
        sb.append("- Em Samsung, isso marca Knox 0x1 de forma PERMANENTE e ")
                .append("irreversivel: Samsung Pay/Wallet, Pasta Segura e afins ")
                .append("podem parar de funcionar para sempre, mesmo voltando ao stock.\n");
        sb.append("- Pode afetar garantia, apps de banco e Play Integrity.\n");
        sb.append("- Firmware/kernel errado = bootloop/brick. So use arquivos ")
                .append("exatos do modelo (").append(Build.MODEL).append(") e do binário atual.\n");
        sb.append("- Este app não executa nenhuma dessas etapas.");
        return sb.toString();
    }

    /**
     * Teste opcional e explícito: `su -c id` com timeout de 8s.
     * So deve ser chamado a partir do toque do usuario, em thread de fundo.
     */
    public static String testSu() {
        Process process = null;
        final StringBuilder output = new StringBuilder();
        try {
            process = new ProcessBuilder("su", "-c", "id")
                    .redirectErrorStream(true)
                    .start();
            final Process p = process;
            Thread reader = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        BufferedReader br = new BufferedReader(
                                new InputStreamReader(p.getInputStream(), "UTF-8"));
                        String line;
                        while ((line = br.readLine()) != null) {
                            synchronized (output) {
                                if (output.length() > 0) {
                                    output.append('\n');
                                }
                                output.append(line);
                            }
                        }
                    } catch (Exception ignored) {
                        // processo encerrado
                    }
                }
            });
            reader.setDaemon(true);
            reader.start();

            boolean finished = process.waitFor(8, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "TIMEOUT (8s): nenhum gerenciador de root respondeu. "
                        + "Provavelmente não ha root ativo, ou o pedido ficou "
                        + "esperando autorização e expirou.";
            }
            reader.join(1000);
            int exit = process.exitValue();
            String out;
            synchronized (output) {
                out = output.toString().trim();
            }
            if (out.contains("uid=0")) {
                return "ROOT ATIVO: `su -c id` respondeu \"" + out + "\" (exit " + exit + ").";
            }
            return "SEM ROOT confirmado por este teste (exit " + exit + ")"
                    + (out.length() > 0 ? ": \"" + out + "\"" : "")
                    + ". Isso é o esperado num aparelho stock/bloqueado.";
        } catch (Exception e) {
            if (process != null) {
                process.destroyForcibly();
            }
            return "SEM ROOT: não foi possível executar `su` (" + e.getMessage()
                    + "). Esperado num aparelho stock/bloqueado.";
        }
    }
}
