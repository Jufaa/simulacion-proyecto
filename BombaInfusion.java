package Component.SimulacionBombaInfusion;

import java.awt.*;

import GenCol.*;

import view.modeling.ViewableAtomic;
import view.modeling.ViewableComponent;
import view.modeling.ViewableDigraph;

/**
 * Bomba de infusion medica
 * 
 * Modelo acoplado DEVS que ensambla los 5 componentes atomicos
 * 
 * Entradas externas:
 *   - ordenMedica
 *   - confirmacionEnfermero
 *   - finBolsa
 * 
 * Salidas externas:
 *   - notificacionAlarma
 *   - registrarEvento
 * 
 *   - Generador crea ordenes de caudal aleatorias
 *   - Controlador evalua si el flujo cumple el objetivo
 *   - Si hay desviacion, escala alarmas progresivamente
 *   - Actuador ajusta o detiene la bomba segun la decision
 *   - Sensor Reporta el caudal real de vuelta al controlador
 */
public class BombaInfusion extends ViewableDigraph {

    public BombaInfusion() {
        super("BombaInfusion");

        ViewableAtomic generador = new Generador("generador", 200, 10);
        ViewableAtomic sensor = new Sensor("sensor");
        ViewableAtomic controlador = new Controlador("controlador");
        ViewableAtomic actuador = new Actuador("actuador");
        ViewableAtomic alarmas = new Alarmas("alarmas");

        add(generador);
        add(sensor);
        add(controlador);
        add(actuador);
        add(alarmas);

        addInport("ordenMedica");
        addInport("confirmacionEnfermero");
        addInport("finBolsa");
        addOutport("notificacionAlarma");
        addOutport("registrarEvento");
        addOutport("registrarCaudal");
        addTestInput("ordenMedica", new doubleEnt(100));
        addTestInput("confirmacionEnfermero", new entity("ok"));
        addTestInput("finBolsa", new entity("fin"));
        
        addCoupling(this, "ordenMedica", controlador, "ordenMedica");    
        addCoupling(this, "confirmacionEnfermero", alarmas, "confirmacionEnfermero");
        addCoupling(this, "finBolsa", controlador, "finBolsa");
        addCoupling(generador, "ordenMedica", controlador, "ordenMedica");    
        addCoupling(sensor, "sensorFlujo", controlador, "sensorFlujo");
        addCoupling(controlador, "ajustarCaudal", actuador, "ajustarCaudal"); 
        addCoupling(controlador, "detenerBomba", actuador, "detenerBomba");
        addCoupling(controlador, "alarmaMedia", alarmas, "alarmaMedia");    
        addCoupling(controlador, "alarmaCritica", alarmas, "alarmaCritica");
        addCoupling(controlador, "alarmaBaja", alarmas, "alarmaBaja");
        addCoupling(actuador, "caudalActual", sensor, "caudalActual"); 
        addCoupling(alarmas, "notificacionAlarma", this, "notificacionAlarma");
        addCoupling(controlador, "registrarEvento", this, "registrarEvento");
        addCoupling(controlador, "registrarCaudal", this, "registrarCaudal");
    }

    public void layoutForSimView() {
        preferredSize = new Dimension(800, 500);
        ((ViewableComponent) withName("generador")).setPreferredLocation(new Point(50, 100));
        ((ViewableComponent) withName("controlador")).setPreferredLocation(new Point(300, 100));
        ((ViewableComponent) withName("sensor")).setPreferredLocation(new Point(300, 250));
        ((ViewableComponent) withName("actuador")).setPreferredLocation(new Point(550, 250));
        ((ViewableComponent) withName("alarmas")).setPreferredLocation(new Point(550, 100));
    }
}
