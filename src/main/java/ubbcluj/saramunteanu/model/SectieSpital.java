package ubbcluj.saramunteanu.model;

import jakarta.persistence.*;

@Entity
@Table(name = "sectii_spital")
public class SectieSpital {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cod_sectie")
    private Integer codSectie;

    @Column(name = "nume_sectie", nullable = false, length = 100)
    private String numeSectie;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cod_spital")
    private Spital spital;

    public SectieSpital() {
    }

    public SectieSpital(String numeSectie, Spital spital) {
        this.numeSectie = numeSectie;
        this.spital = spital;
    }

    public Integer getCodSectie() {
        return codSectie;
    }

    public String getNumeSectie() {
        return numeSectie;
    }

    public void setNumeSectie(String numeSectie) {
        this.numeSectie = numeSectie;
    }

    public Spital getSpital() {
        return spital;
    }

    public void setSpital(Spital spital) {
        this.spital = spital;
    }

    public Integer getCodSpital() {
        return spital == null ? null : spital.getCodSpital();
    }
}

