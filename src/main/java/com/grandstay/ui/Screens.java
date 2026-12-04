package com.grandstay.ui;

import com.grandstay.crud.CrudView;
import com.grandstay.crud.Entities;
import com.grandstay.model.Department;
import com.grandstay.reports.ReportsView;
import com.grandstay.views.BillingView;
import com.grandstay.views.FrontDeskView;
import com.grandstay.views.GuestsView;
import com.grandstay.views.ReservationsView;
import javafx.scene.Node;

import java.util.ResourceBundle;

/** Maps each department to its screen. Custom screens first, generic CRUD for the rest. */
public final class Screens {
    private Screens() { }

    public static Node create(Department d, ResourceBundle rb, Runnable back) {
        return switch (d) {
            case GUESTS -> Ui.scroll(new GuestsView());
            case RESERVATIONS -> Ui.scroll(new ReservationsView());
            case CHECKIN -> Ui.scroll(new FrontDeskView());
            case BILLING -> Ui.scroll(new BillingView());
            case REPORTS -> Ui.scroll(new ReportsView(rb, back));
            default -> new CrudView(Entities.of(d), back);
        };
    }
}
