package com.shopledger.api;

import com.shopledger.api.ApiDtos.OrderLineView;
import com.shopledger.api.ApiDtos.OrderView;
import java.util.Locale;

final class InvoiceHtml {
    private InvoiceHtml() {}
    static String render(OrderView order) {
        StringBuilder rows = new StringBuilder();
        int index = 1;
        for (OrderLineView line : order.items()) {
            rows.append("<tr><td>").append(index++).append("</td><td>").append(esc(line.name()))
                .append("</td><td>").append(esc(line.hsn())).append("</td><td>").append(line.qty())
                .append("</td><td>").append(line.gstPercent()).append("%</td><td>")
                .append(money(line.discount())).append("</td><td>").append(money(line.tax()))
                .append("</td><td>").append(money(line.gross())).append("</td></tr>");
        }
        return "<!doctype html><html><head><meta charset=\"utf-8\"><title>ShopLedger invoice #" + order.id() + "</title>" +
            "<style>body{font:15px Arial,sans-serif;color:#172b3a;margin:32px}main{max-width:900px;margin:auto}table{width:100%;border-collapse:collapse;margin:24px 0}th,td{border-bottom:1px solid #ccd5df;padding:10px;text-align:left}.sum{margin-left:auto;width:320px}.right{text-align:right}.muted{color:#65778a}@media print{button{display:none}body{margin:0}}</style>" +
            "</head><body><main><button onclick=\"window.print()\">Print</button><p class=\"muted\">Corner Shop Kirana &amp; Wholesale</p><h1>Tax Invoice #" + order.id() + "</h1>" +
            "<p>Date: " + esc(String.valueOf(order.date())) + " · Billed to: " + esc(order.customer()) + " · Payment: " + esc(order.paymentMode()) + "</p>" +
            "<table><thead><tr><th>#</th><th>Item</th><th>HSN</th><th>Qty</th><th>GST</th><th>Discount</th><th>GST amount</th><th>Gross</th></tr></thead><tbody>" + rows + "</tbody></table>" +
            "<table class=\"sum\"><tr><td>Subtotal</td><td class=\"right\">" + money(order.subtotal()) + "</td></tr>" +
            "<tr><td>Coupon " + esc(order.coupon()) + "</td><td class=\"right\">-" + money(order.discount()) + "</td></tr>" +
            "<tr><td>CGST</td><td class=\"right\">" + money(order.cgst()) + "</td></tr><tr><td>SGST</td><td class=\"right\">" + money(order.sgst()) + "</td></tr>" +
            "<tr><th>Total</th><th class=\"right\">" + money(order.total()) + "</th></tr></table></main></body></html>";
    }
    private static String money(java.math.BigDecimal value) { return "₹" + value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(); }
    private static String esc(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
