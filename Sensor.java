package Component.SimulacionBombaInfusion;

import java.awt.Color;

import GenCol.doubleEnt;

import model.modeling.message;

import view.modeling.ViewableAtomic;

/**
 * Sensor de flujo (atomic).
 * 
 * Modelo atómico DEVS que mide el caudal actual de la bomba
 * y lo reporta periodicamente al controlador
 * 
 * - Recibe el caudal real del actuador
 * - Cada 1 segundo emite la medicion hacia el controlador
 */
public class Sensor extends ViewableAtomic {

    protected double caudalActual;

    public Sensor() {
        this("Sensor");
    }

    public Sensor(String name) {
        super(name);
        addInport("caudalActual");
        addOutport("sensorFlujo");
        setBackgroundColor(Color.CYAN);
    }

    public void initialize() {
        caudalActual = 0;
        holdIn("midiendo", 1);
        super.initialize();
    }

    public void deltext(double e, message x) {
        Continue(e);
        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "caudalActual", i)) {
                caudalActual = ((doubleEnt) x.getValOnPort("caudalActual", i)).getv();
            }
        }
    }

    public void deltint() {
        holdIn("midiendo", 1);
    }

    public message out() {
        message m = new message();
        m.add(makeContent("sensorFlujo", new doubleEnt(caudalActual)));
        return m;
    }

    public String getTooltipText() {
        return super.getTooltipText()
            + "\n Caudal actual: " + caudalActual;
    }
}
