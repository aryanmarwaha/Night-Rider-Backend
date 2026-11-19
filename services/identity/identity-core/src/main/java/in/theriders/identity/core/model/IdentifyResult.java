package in.theriders.identity.core.model;

public record IdentifyResult(boolean isPasswordSet, IssuedStep1Token step1Token) {
}
