package PACKAGE_PLACEHOLDER;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Bloqueo con huella / rostro, con el PIN, patrón o contraseña del móvil como alternativa. */
@CapacitorPlugin(name = "BiometricLock")
public class BiometricLockPlugin extends Plugin {

    private static final int BIO_OR_CREDENTIAL =
            BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
    private static final int BIO_ONLY = BiometricManager.Authenticators.BIOMETRIC_WEAK;

    /** Devuelve los autenticadores que el dispositivo admite, o 0 si no hay ninguno configurado. */
    private int pickAuthenticators() {
        BiometricManager bm = BiometricManager.from(getContext());
        if (bm.canAuthenticate(BIO_OR_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS) {
            return BIO_OR_CREDENTIAL;
        }
        if (bm.canAuthenticate(BIO_ONLY) == BiometricManager.BIOMETRIC_SUCCESS) {
            return BIO_ONLY;
        }
        return 0;
    }

    @PluginMethod
    public void isAvailable(PluginCall call) {
        int auth = pickAuthenticators();
        JSObject ret = new JSObject();
        ret.put("available", auth != 0);
        ret.put("withCredential", (auth & BiometricManager.Authenticators.DEVICE_CREDENTIAL) != 0);
        call.resolve(ret);
    }

    @PluginMethod
    public void authenticate(final PluginCall call) {
        final int auth = pickAuthenticators();
        if (auth == 0) {
            call.reject("unavailable");
            return;
        }
        final String title = call.getString("title", "Mi Garaje");
        final String subtitle = call.getString("subtitle", "");

        getActivity().runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    FragmentActivity activity = getActivity();
                    BiometricPrompt prompt = new BiometricPrompt(
                            activity,
                            ContextCompat.getMainExecutor(activity),
                            new BiometricPrompt.AuthenticationCallback() {
                                @Override
                                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                                    call.resolve();
                                }

                                @Override
                                public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                                    boolean cancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED
                                            || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                            || errorCode == BiometricPrompt.ERROR_CANCELED;
                                    call.reject(cancelled ? "cancelled" : errString.toString(), String.valueOf(errorCode));
                                }
                            });

                    BiometricPrompt.PromptInfo.Builder info = new BiometricPrompt.PromptInfo.Builder()
                            .setTitle(title)
                            .setAllowedAuthenticators(auth);
                    if (subtitle != null && !subtitle.isEmpty()) {
                        info.setSubtitle(subtitle);
                    }
                    if ((auth & BiometricManager.Authenticators.DEVICE_CREDENTIAL) == 0) {
                        info.setNegativeButtonText("Cancelar");
                    }
                    prompt.authenticate(info.build());
                } catch (Exception e) {
                    call.reject("No se pudo iniciar la verificación: " + e.getMessage());
                }
            }
        });
    }
}
