package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.persistence.Embeddable;

// Bir besine ait özel porsiyon seçeneğinin adını ve gram cinsinden net ağırlığını tutan gömülebilir (Embeddable) değer sınıfıdır.
@Embeddable
public class PortionOption {

    // Kullanıcıya gösterilen porsiyon adıdır (Örn: "1 Porsiyon Tabak (220g)").
    private String label;
    // Porsiyonun gram cinsinden net ağırlık karşılığıdır (gramWeight veya grams alan adlarını destekler).
    @JsonAlias({"grams", "weight"})
    private Double gramWeight;

    // JPA için parametresiz varsayılan yapıcı metottur.
    public PortionOption() {
    }

    // Porsiyon etiketi ve gram ağırlığı ile yeni bir porsiyon seçeneği oluşturan yapıcı metottur.
    public PortionOption(String label, Double gramWeight) {
        this.label = label;
        this.gramWeight = gramWeight;
    }

    // Porsiyonun görünür etiketini döndürür.
    public String getLabel() {
        return label;
    }

    // Porsiyonun görünür etiketini günceller.
    public void setLabel(String label) {
        this.label = label;
    }

    // Porsiyonun gram ağırlığını döndürür.
    public Double getGramWeight() {
        return gramWeight;
    }

    // Porsiyonun gram ağırlığını günceller.
    public void setGramWeight(Double gramWeight) {
        this.gramWeight = gramWeight;
    }
}
