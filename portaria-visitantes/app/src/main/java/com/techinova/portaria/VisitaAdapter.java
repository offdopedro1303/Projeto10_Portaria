package com.techinova.portaria;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.techinova.portaria.model.Visita;

import java.util.List;

/**
 * Adapter usado nas duas telas:
 * - modo anfitrião: toque no cartão mostra o QR da visita; status em destaque;
 * - modo porteiro: horário de entrada e botão "Registrar saída".
 */
public class VisitaAdapter extends RecyclerView.Adapter<VisitaAdapter.VH> {

    public interface Acao {
        void aoAcionar(Visita visita);
    }

    private final List<Visita> itens;
    private final boolean modoPorteiro;
    private final Acao acao;

    public VisitaAdapter(List<Visita> itens, boolean modoPorteiro, Acao acao) {
        this.itens = itens;
        this.modoPorteiro = modoPorteiro;
        this.acao = acao;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_visita, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Visita v = itens.get(position);
        h.tvNome.setText(v.getNomeVisitante());
        h.tvEmpresa.setText(v.getEmpresa());

        if (modoPorteiro) {
            h.tvInfo.setText("Entrada às " + Datas.formatarHora(v.getEntradaEm())
                    + "  •  Previsto " + v.getHoraPrevista());
            h.tvStatus.setVisibility(View.GONE);
            h.tvDica.setVisibility(View.GONE);
            h.btnSaida.setVisibility(View.VISIBLE);
            h.btnSaida.setOnClickListener(x -> acao.aoAcionar(v));
            h.card.setOnClickListener(null);
            h.card.setClickable(false);
        } else {
            h.tvInfo.setText(Datas.formatarData(v.getData()) + " às " + v.getHoraPrevista());
            h.tvStatus.setVisibility(View.VISIBLE);
            h.tvDica.setVisibility(View.VISIBLE);
            h.btnSaida.setVisibility(View.GONE);
            definirStatus(h.tvStatus, v.getStatus());
            h.card.setClickable(true);
            h.card.setOnClickListener(x -> acao.aoAcionar(v));
        }
    }

    private void definirStatus(TextView tv, String status) {
        if (Visita.DENTRO.equals(status)) {
            tv.setText("Dentro da fábrica");
            tv.setBackgroundResource(R.drawable.bg_chip_dentro);
            tv.setTextColor(ContextCompat.getColor(tv.getContext(), R.color.chip_dentro_text));
        } else if (Visita.FINALIZADA.equals(status)) {
            tv.setText("Finalizada");
            tv.setBackgroundResource(R.drawable.bg_chip_finalizada);
            tv.setTextColor(ContextCompat.getColor(tv.getContext(), R.color.chip_finalizada_text));
        } else {
            tv.setText("Agendada");
            tv.setBackgroundResource(R.drawable.bg_chip_agendada);
            tv.setTextColor(ContextCompat.getColor(tv.getContext(), R.color.chip_agendada_text));
        }
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final View card;
        final TextView tvNome, tvEmpresa, tvInfo, tvStatus, tvDica;
        final MaterialButton btnSaida;

        VH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.card);
            tvNome = itemView.findViewById(R.id.tvNome);
            tvEmpresa = itemView.findViewById(R.id.tvEmpresa);
            tvInfo = itemView.findViewById(R.id.tvInfo);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvDica = itemView.findViewById(R.id.tvDica);
            btnSaida = itemView.findViewById(R.id.btnSaida);
        }
    }
}
