package com.shopledger.api;

import com.shopledger.api.ApiDtos.*;
import com.shopledger.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders = orders; }

    @GetMapping("/orders")
    public List<OrderView> list(@RequestParam(defaultValue = "all") String status,
                                @RequestParam(defaultValue = "") String search,
                                @RequestParam(defaultValue = "") String from,
                                @RequestParam(defaultValue = "") String to) {
        return orders.list(status, search, from, to);
    }
    @GetMapping("/orders/{id}") public OrderView get(@PathVariable Long id) { return orders.get(id); }
    @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED)
    public OrderView place(@Valid @RequestBody PlaceOrderRequest request) { return orders.place(request); }
    @PostMapping("/orders/{id}/cancel") public OrderView cancel(@PathVariable Long id, @RequestBody(required = false) CancelRequest request) {
        return orders.cancel(id, request == null ? "Cancelled from order desk" : request.reason());
    }
    @GetMapping(value = "/orders/{id}/invoice", produces = MediaType.TEXT_HTML_VALUE)
    public String invoice(@PathVariable Long id) { return InvoiceHtml.render(orders.get(id)); }
    public record CancelRequest(String reason) {}
}
