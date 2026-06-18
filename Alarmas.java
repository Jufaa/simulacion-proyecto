package Component.SimulacionBombaInfusion;

import java.awt.Color;

import GenCol.entity;

import model.modeling.message;

import view.modeling.ViewableAtomic;

/**
 * Modulo de alarmas (atomic)
 * 
 * Modelo atómico DEVS que gestiona las notificaciones de alarma
 * de la bomba de infusion medica
 * 
 *   - alarmaCritica: espera confirmacion del enfermero
 *   - Si no se confirma, repite cada 10s
 *   - confirmacionEnfermero:  silencia la alarma
 *   - alarmaBaja/media: notificacion unica
 */
public class Alarmas extends ViewableAtomic {

    protected String tipoAlarmaActual;

    public Alarmas() {
        this("Alarmas");
    }

    public Alarmas(String name) {
        super(name);
        addInport("alarmaBaja");
        addInport("alarmaMedia");
        addInport("alarmaCritica");
        addInport("confirmacionEnfermero");
        addOutport("notificacionAlarma");
        setBackgroundColor(Color.RED);
    }

    public void initialize() {
        tipoAlarmaActual = "";
        holdIn("pasivo", INFINITY);
        super.initialize();
    }

    public void deltext(double e, message x) {
        Continue(e);

        // Recibe alarma critica
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "alarmaCritica", i)) {
                tipoAlarmaActual = "critica";
                holdIn("esperandoConf", 30);
                return;
            }
        }

        // Recibe confirmacion del enfermero
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "confirmacionEnfermero", i)) {
                if (phaseIs("esperandoConf") || phaseIs("repitiendo")) {
                    holdIn("pasivo", INFINITY);
                    return;
                }
            }
        }

        // Recibe alarma baja
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "alarmaBaja", i)) {
                tipoAlarmaActual = "baja";
                holdIn("emitiendoNormal", 0);
                return;
            }
        }

        // Recibe alarma media
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "alarmaMedia", i)) {
                tipoAlarmaActual = "media";
                holdIn("emitiendoNormal", 0);
                return;
            }
        }
    }

    public void deltint() {
        if (phaseIs("esperandoConf") || phaseIs("repitiendo")) {
            holdIn("repitiendo", 10);
        } else if (phaseIs("emitiendoNormal")) {
            holdIn("pasivo", INFINITY);
        } else {
            passivate();
        }
    }

    public message out() {
        message m = new message();
        if (!phaseIs("pasivo")) {
            m.add(makeContent("notificacionAlarma", new entity("alarma_" + tipoAlarmaActual)));
        }
        return m;
    }

    public String getTooltipText() {
        return super.getTooltipText()
            + "\n Fase: " + phase
            + "\n Tipo alarma: " + tipoAlarmaActual;
    }
}
