package Component.SimulacionBombaInfusion;

import java.awt.Color;

import GenCol.doubleEnt;
import model.modeling.message;

import view.modeling.ViewableAtomic;

/**
 * Generador de ordenes medicas (atomic)
 * 
 * Modelo atómico devs que genera ordenes de caudal aleatorias
 * para la bomba de infusion medica
 * 
 * Emite un caudal aleatorio entre 0 y 200 en el puerto "ordenMedica"
 * El tiempo entre generaciones es aleatorio (1 a maxTiempo)
 */
public class Generador extends ViewableAtomic {

    protected double caudal;        // c : R — estado que guarda el caudal generado
    protected double maxTiempo;     // limite superior para el tiempo aleatorio entre generaciones

    public Generador() {
        this("Generador", 200, 10);
    }

    public Generador(String name, double maxCaudal, double maxTiempo) {
        super(name);                              // ViewableAtomic: modelo base DEVS
        addOutport("ordenMedica");                // Y = {ordenMedica : R} — puerto de salida
        this.maxTiempo = maxTiempo;
        setBackgroundColor(Color.ORANGE);
    }

    public void initialize() {
        caudal = 0;                                // estado inicial: caudal en 0
        holdIn("generando", 1.0);                  // σ = 1.0: primer evento interno en 1 unidad de tiempo
        super.initialize();
    }

    public void deltext(double e, message x) {    // δext — TRANSICION EXTERNA (recibe mensajes de otros atomos)
        Continue(e);                              // σ = σ - e (decrementa el tiempo restante por el tiempo transcurrido)
    }

    public void deltint() {                        // δint — TRANSICION INTERNA (se ejecuta cuando σ llega a 0)
        caudal = Math.random() * 200;             // c = nuevoCaudal(0, 200) — genera caudal aleatorio
        double tiempo = Math.random() * maxTiempo + 1;  // σ = tiempoAleatorio() — tiempo hasta el proximo evento
        holdIn("generando", tiempo);              // queda en fase "generando" con nuevo sigma
    }

    public message out() {                         // λ — FUNCION DE SALIDA (genera el mensaje que se envia)
        message m = new message();
        m.add(makeContent("ordenMedica", new doubleEnt(caudal)));  // ordenMedica = c
        return m;
    }

    public String getTooltipText() {
        return super.getTooltipText()
            + "\n Caudal generado: " + caudal
            + "\n Max tiempo: " + maxTiempo;
    }
}
