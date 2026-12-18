package com.linkguard.app.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import java.util.List;

/** Sous-ensemble de la réponse RDAP « domain » (RFC 9083). Tous les champs sont optionnels. */
public class RdapResponse {
    public String ldhName;
    public String handle;
    public List<String> status;
    public List<Event> events;
    public List<Entity> entities;

    public static class Event {
        public String eventAction;
        public String eventDate;
    }

    public static class Entity {
        public List<String> roles;
        public JsonArray vcardArray;
    }

    /** Retourne la date (AAAA-MM-JJ) de l'événement demandé, ou null. */
    public String eventDate(String action) {
        if (events == null) return null;
        for (Event e : events) {
            if (e != null && action.equalsIgnoreCase(e.eventAction)
                    && e.eventDate != null && e.eventDate.length() >= 10) {
                return e.eventDate.substring(0, 10);
            }
        }
        return null;
    }

    /** Nom du registrar (entité de rôle « registrar », propriété vCard « fn »), ou null. */
    public String registrarName() {
        if (entities == null) return null;
        for (Entity en : entities) {
            if (en == null || en.roles == null || en.vcardArray == null) continue;
            boolean isRegistrar = false;
            for (String r : en.roles) {
                if ("registrar".equalsIgnoreCase(r)) isRegistrar = true;
            }
            if (!isRegistrar) continue;
            try {
                if (en.vcardArray.size() < 2) continue;
                JsonArray props = en.vcardArray.get(1).getAsJsonArray();
                for (JsonElement p : props) {
                    JsonArray prop = p.getAsJsonArray();
                    if (prop.size() >= 4 && "fn".equals(prop.get(0).getAsString())) {
                        return prop.get(3).getAsString();
                    }
                }
            } catch (RuntimeException ignored) {
                // vCard mal formée : on ignore
            }
        }
        return null;
    }
}
