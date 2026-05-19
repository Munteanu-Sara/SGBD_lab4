package ubbcluj.saramunteanu.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "spital")
public class Spital {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cod_spital")
    private Integer codSpital;

    @Column(name = "nume_spital", nullable = false, length = 100)
    private String numeSpital;

    @Column(name = "adresa", length = 100)
    private String adresa;

    @OneToMany(mappedBy = "spital", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<SectieSpital> sectii = new ArrayList<>();

    public Spital() {
    }

    public Spital(String numeSpital, String adresa) {
        this.numeSpital = numeSpital;
        this.adresa = adresa;
    }

    public Integer getCodSpital() {
        return codSpital;
    }

    public String getNumeSpital() {
        return numeSpital;
    }

    public void setNumeSpital(String numeSpital) {
        this.numeSpital = numeSpital;
    }

    public String getAdresa() {
        return adresa;
    }

    public void setAdresa(String adresa) {
        this.adresa = adresa;
    }

    public List<SectieSpital> getSectii() {
        return sectii;
    }
}
