package com.adrnhvis.mechanicutilization.model.response;

/** Pembungkus balasan {"data": T}. */
public record Wrapped<T>(T data) {}
