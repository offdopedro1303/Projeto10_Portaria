package com.techinova.portaria.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

import java.util.HashMap;
import java.util.Map;

/**
 * Documento da coleção visitas/{id}.
 * status: AGENDADA -> DENTRO -> FINALIZADA
 */
public class Visita {

    public static final String AGENDADA = "AGENDADA";
    public static final String DENTRO = "DENTRO";
    public static final String FINALIZADA = "FINALIZADA";

    private String id;
    private String nomeVisitante;
    private String empresa;
    private String anfitriaoUid;
    private String data;         // "yyyy-MM-dd"
    private String horaPrevista; // "HH:mm"
    private String status;
    private Timestamp entradaEm;
    private Timestamp saidaEm;

    public Visita() {
        // Construtor vazio exigido pelo Firestore
    }

    /**
     * Documento novo. Só os 6 campos aceitos pelas regras do Firestore:
     * entradaEm e saidaEm NÃO são gravados na criação (nem como null).
     */
    public static Map<String, Object> novoDocumento(String nomeVisitante, String empresa,
                                                    String anfitriaoUid, String data,
                                                    String horaPrevista) {
        Map<String, Object> m = new HashMap<>();
        m.put("nomeVisitante", nomeVisitante);
        m.put("empresa", empresa);
        m.put("anfitriaoUid", anfitriaoUid);
        m.put("data", data);
        m.put("horaPrevista", horaPrevista);
        m.put("status", AGENDADA);
        return m;
    }

    // O id vem do documento e não é gravado como campo.
    @Exclude
    public String getId() { return id; }

    @Exclude
    public void setId(String id) { this.id = id; }

    public String getNomeVisitante() { return nomeVisitante; }
    public void setNomeVisitante(String nomeVisitante) { this.nomeVisitante = nomeVisitante; }

    public String getEmpresa() { return empresa; }
    public void setEmpresa(String empresa) { this.empresa = empresa; }

    public String getAnfitriaoUid() { return anfitriaoUid; }
    public void setAnfitriaoUid(String anfitriaoUid) { this.anfitriaoUid = anfitriaoUid; }

    public String getData() { return data; }
    public void setData(String data) { this.data = data; }

    public String getHoraPrevista() { return horaPrevista; }
    public void setHoraPrevista(String horaPrevista) { this.horaPrevista = horaPrevista; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getEntradaEm() { return entradaEm; }
    public void setEntradaEm(Timestamp entradaEm) { this.entradaEm = entradaEm; }

    public Timestamp getSaidaEm() { return saidaEm; }
    public void setSaidaEm(Timestamp saidaEm) { this.saidaEm = saidaEm; }
}
