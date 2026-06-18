package Component.SimulacionBombaInfusion;

import java.awt.Color;

import GenCol.doubleEnt;
import GenCol.entity;

import model.modeling.message;

import view.modeling.ViewableAtomic;

/**
 * Controlador de bomba de infusion (atomic)
 * 
 * Modelo atómico DEVS que evalua el flujo de la bomba contra
 * el caudal objetivo y gestiona alarmas ante desviaciones
 * 
 * - Cuando detecta desviación > 10% del caudal objetivo:
 *   alarma media → critica → detiene bomba
 * - Si el flujo se corrige, vuelve a normal
 * - Si se acaba la bolsa, detiene la bomba y avisa
 */
public class Controlador extends ViewableAtomic {

    protected double cObj;
    protected double flujoActual;

    public Controlador() {
        this("Controlador");
    }

    public Controlador(String name) {
        super(name);
        addInport("ordenMedica");
        addInport("sensorFlujo");
        addInport("finBolsa");
        addInport("confirmacionEnfermero");
        addOutport("ajustarCaudal");
        addOutport("detenerBomba");
        addOutport("alarmaMedia");
        addOutport("alarmaCritica");
        addOutport("alarmaBaja");
        addOutport("registrarEvento");
        addOutport("registrarCaudal");
        setBackgroundColor(Color.YELLOW);
    }

    public void initialize() {
        cObj = 0;
        flujoActual = 0;
        holdIn("detenido", INFINITY);
        super.initialize();
    }

    public void deltext(double e, message x) {
        Continue(e);

        // Recibe orden medica
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "ordenMedica", i)) {
                cObj = ((doubleEnt) x.getValOnPort("ordenMedica", i)).getv();
                if (cObj == 0) {
                    holdIn("detenido", INFINITY);
                } else {
                    holdIn("normal", 0);
                }
                return;
            }
        }

        // Recibe fin de bolsa
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "finBolsa", i)) {
                if (!phaseIs("detenido")) {
                    holdIn("finBolsaCR", 60);
                    return;
                }
            }
        }

        // Recibe confirmacion del enfermero
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "confirmacionEnfermero", i)) {
                if (phaseIs("critica")) {
                    holdIn("detenido", INFINITY);
                    return;
                }
            }
        }

        // Recibe medicion del sensor
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "sensorFlujo", i)) {
                flujoActual = ((doubleEnt) x.getValOnPort("sensorFlujo", i)).getv();
                double desvio = Math.abs(flujoActual - cObj);
                double umbral = cObj * 0.1;

                // Registrar caudal objetivo vs actual
                if (cObj > 0) {
                    holdIn(phase, 0);
                }

                if (phaseIs("normal")) {
                    if (desvio > umbral) {
                        holdIn("evaluandoDesvio", 5);
                        return;
                    }
                } else if (phaseIs("evaluandoDesvio") || phaseIs("esperandoCorreccion")) {
                    if (desvio > umbral) {
                        sigma = sigma - e;
                        if (sigma < 0) sigma = 0;
                        return;
                    } else {
                        holdIn("normal", INFINITY);
                        return;
                    }
                }
            }
        }
    }

    public void deltint() {                            // δint — TRANSICION INTERNA
        if (phaseIs("normal")) {
            holdIn("normal", INFINITY);                // σ = ∞ — se queda esperando
        } else if (phaseIs("evaluandoDesvio")) {
            holdIn("esperandoCorreccion", 15);          // σ = 15 — espera correccion
        } else if (phaseIs("esperandoCorreccion")) {
            holdIn("critica", 0);                      // σ = 0 — escala a critica
        } else if (phaseIs("critica")) {
            holdIn("detenido", INFINITY);              // σ = ∞ — se detiene
        } else if (phaseIs("finBolsaCR")) {
            holdIn("detenido", INFINITY);              // σ = ∞ — se detiene
        } else {
            passivate();                               // se duerme si no hay nada que hacer
        }
    }

    public message out() {                              // λ — FUNCION DE SALIDA
        message m = new message();

        if (phaseIs("normal")) {
            m.add(makeContent("ajustarCaudal", new doubleEnt(cObj)));          // ajustarCaudal = cObj
            m.add(makeContent("registrarEvento", new entity("orden_ok:" + cObj)));
        } else if (phaseIs("evaluandoDesvio")) {
            m.add(makeContent("alarmaMedia", new entity("alarma")));           // alarmaMedia = alarma
            m.add(makeContent("registrarEvento", new entity("alarma_media:desvio>" + (cObj * 0.1))));
        } else if (phaseIs("esperandoCorreccion")) {
            m.add(makeContent("alarmaCritica", new entity("alarma")));         // alarmaCritica = alarma
            m.add(makeContent("registrarEvento", new entity("alarma_critica:desvio_persistente")));
        } else if (phaseIs("critica")) {
            m.add(makeContent("detenerBomba", new entity("stop")));           // detenerBomba = stop
            m.add(makeContent("registrarEvento", new entity("detener:critica")));
        } else if (phaseIs("finBolsaCR")) {
            m.add(makeContent("alarmaBaja", new entity("alarma")));           // alarmaBaja = alarma
            m.add(makeContent("detenerBomba", new entity("stop")));           // detenerBomba = stop
            m.add(makeContent("registrarEvento", new entity("detener:fin_bolsa")));
        }

        // registrar caudal objetivo vs actual (siempre que hay un cObj activo)
        if (cObj > 0) {
            m.add(makeContent("registrarCaudal", new entity(
                "caudal:obj=" + String.format(java.util.Locale.US, "%.2f", cObj)
                + ",actual=" + String.format(java.util.Locale.US, "%.2f", flujoActual)
                + ",fase=" + phase)));
        }

        return m;
    }

    public String getTooltipText() {
        return super.getTooltipText()
            + "\n Fase: " + phase
            + "\n Caudal objetivo: " + cObj
            + "\n Flujo actual: " + flujoActual;
    }
}
