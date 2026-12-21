
package signaldesk.gateway.service;

public record RateLimitResult(boolean allowed, long remaining) {
}
