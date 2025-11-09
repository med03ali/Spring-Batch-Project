package ma.ac.emi.demo;

import java.io.Serializable;

public record ReportingData(BillingData billingData, double billingTotal){
}
