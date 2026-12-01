package com.techinova.portaria;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.techinova.portaria.model.Visita;

/**
 * NC7: guarda o QR Code exibido e o estado "salvando" enquanto a tela gira.
 * Também faz a gravação da visita (C1), então o resultado chega mesmo que a
 * Activity seja recriada no meio do salvamento. O ViewModel não guarda Views.
 */
public class AnfitriaoViewModel extends ViewModel {

    /** Dados exibidos junto ao QR Code. O conteúdo do QR é o id do documento. */
    public static class QrInfo {
        public final String id;
        public final String nome;
        public final String empresa;
        public final String data;   // yyyy-MM-dd
        public final String hora;   // HH:mm
        /** true só logo após agendar: a tela usa isso para limpar o formulário uma vez. */
        public boolean recemCriada;

        public QrInfo(String id, String nome, String empresa, String data, String hora,
                      boolean recemCriada) {
            this.id = id;
            this.nome = nome;
            this.empresa = empresa;
            this.data = data;
            this.hora = hora;
            this.recemCriada = recemCriada;
        }
    }

    private static final long TEMPO_LIMITE_MS = 20_000;

    private final MutableLiveData<QrInfo> qr = new MutableLiveData<>();
    private final MutableLiveData<Boolean> salvando = new MutableLiveData<>(false);
    private final MutableLiveData<String> mensagem = new MutableLiveData<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    public LiveData<QrInfo> getQr() { return qr; }
    public LiveData<Boolean> getSalvando() { return salvando; }
    public LiveData<String> getMensagem() { return mensagem; }

    public void mostrarQr(QrInfo info) { qr.setValue(info); }

    public void consumirMensagem() { mensagem.setValue(null); }

    /** C1: grava a visita (AGENDADA) e, ao confirmar, publica o QR com o id do documento. */
    public void agendar(String nome, String empresa, String data, String hora) {
        // Proteção contra toques repetidos: enquanto salva, novas chamadas são ignoradas.
        if (Boolean.TRUE.equals(salvando.getValue())) return;

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            mensagem.setValue("Sessão expirada. Entre novamente.");
            return;
        }

        salvando.setValue(true);
        // O id é gerado localmente e é ele que vai no QR Code.
        DocumentReference ref = FirebaseFirestore.getInstance().collection("visitas").document();

        final boolean[] avisouDemora = {false};
        Runnable demora = () -> {
            avisouDemora[0] = true;
            salvando.setValue(false);
            mensagem.setValue("A conexão está lenta. Se a visita aparecer em \"Minhas visitas\", "
                    + "não cadastre de novo.");
        };
        handler.postDelayed(demora, TEMPO_LIMITE_MS);

        ref.set(Visita.novoDocumento(nome, empresa, uid, data, hora))
                .addOnSuccessListener(v -> {
                    handler.removeCallbacks(demora);
                    salvando.setValue(false);
                    qr.setValue(new QrInfo(ref.getId(), nome, empresa, data, hora, true));
                    mensagem.setValue("Visita agendada com sucesso!");
                })
                .addOnFailureListener(e -> {
                    handler.removeCallbacks(demora);
                    salvando.setValue(false);
                    if (e instanceof FirebaseFirestoreException
                            && ((FirebaseFirestoreException) e).getCode()
                            == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        mensagem.setValue("Sem permissão para agendar. Verifique se seu perfil é "
                                + "de anfitrião e se a data não é anterior a hoje.");
                    } else {
                        mensagem.setValue("Não foi possível agendar. Verifique a conexão e "
                                + "tente de novo.");
                    }
                });
    }

    @Override
    protected void onCleared() {
        handler.removeCallbacksAndMessages(null);
    }
}
