package Component.SimulacionBombaInfusion;

import java.awt.Color;

import GenCol.doubleEnt;

import model.modeling.message;

import view.modeling.ViewableAtomic;

/**
 * Actuador de la bomba de infusion
 * 
 * Modelo atomico DEVS que ajusta o detiene el caudal de la bomba
 * segun las ordenes recibidas del controlador
 * 
 * - Recibe la orden de caudal del controlador y la aplica
 * - Tarda 0.5 unidades de tiempo en ajustarse
 * - Despues de ajustar, vuelve a reposo y reporta el nuevo caudal
 */
public class Actuador extends ViewableAtomic {

    protected double caudal;

    public Actuador() {
        this("Actuador");
    }

    public Actuador(String name) {
        super(name);
        addInport("ajustarCaudal");
        addInport("detenerBomba");
        addOutport("caudalActual");
        setBackgroundColor(Color.GREEN);
    }

    public void initialize() {
        caudal = 0;
        holdIn("reposo", INFINITY);
        super.initialize();
    }

    public void deltext(double e, message x) {
        Continue(e);

        // Recibe orden de ajustar caudal
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "ajustarCaudal", i)) {
                caudal = ((doubleEnt) x.getValOnPort("ajustarCaudal", i)).getv();
                holdIn("ajustando", 0.5);
                return;
            }
        }

        // Recibe orden de detener
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "detenerBomba", i)) {
                caudal = 0;
                holdIn("ajustando", 0.5);
                return;
            }
        }
    }

    public void deltint() {
        holdIn("reposo", INFINITY);
    }

    public message out() {
        message m = new message();
        if (phaseIs("ajustando")) {
            m.add(makeContent("caudalActual", new doubleEnt(caudal)));
        }
        return m;
    }

    public String getTooltipText() {
        return super.getTooltipText()
            + "\n Fase: " + phase
            + "\n Caudal: " + caudal;
    }
}
