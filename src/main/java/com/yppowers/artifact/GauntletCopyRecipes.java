package com.yppowers.artifact;

import com.yppowers.core.PowerId;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Registry of Gauntlet of Darkness power-copy rituals. Each power demands four
 * thematic ritual items; the bearer must find them all, then slay the target
 * while carrying them, before the Gauntlet will let them copy that power.
 * <p>
 * The poems are deliberately obscure -- the Gauntlet whispers hints without
 * naming anything plainly. The bearer must piece the ritual together, or never
 * steal the power at all.
 * <p>
 * Recipe payloads (item ids and poem lines) are sealed with a runtime cipher so
 * they cannot be read directly from the source or a source jar. They exist in
 * plaintext only in memory after the recipes are decoded on class load.
 */
public final class GauntletCopyRecipes {
    private GauntletCopyRecipes() {}

    private static final byte[] SEAL_KEY = {
            (byte) 0x53, (byte) 0x59, (byte) 0x50, (byte) 0x57, (byte) 0x52, (byte) 0x73, (byte) 0x21, (byte) 0x5f, (byte) 0x47, (byte) 0x61, (byte) 0x75, (byte) 0x6e, (byte) 0x74, (byte) 0x6c, (byte) 0x65, (byte) 0x74
    };
    private static final int SEAL_OFFSET = 7;

    /** Decode a sealed recipe payload (XOR stream + Base64). */
    private static String reveal(String sealed) {
        byte[] data = Base64.getDecoder().decode(sealed);
        byte[] plain = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            plain[i] = (byte) (data[i] ^ SEAL_KEY[(i + SEAL_OFFSET) % SEAL_KEY.length]);
        }
        return new String(plain, StandardCharsets.UTF_8);
    }

    /** Resolve a sealed registry id into its item. */
    private static Item item(String sealed) {
        Identifier id = Identifier.of(reveal(sealed));
        if (!Registries.ITEM.containsId(id)) {
            throw new IllegalStateException("Unknown Gauntlet ritual item: " + id);
        }
        return Registries.ITEM.get(id);
    }

    public static final Map<PowerId, GauntletCopyRecipe> RECIPES = Map.ofEntries(
        java.util.Map.entry(PowerId.DIVINITY, new GauntletCopyRecipe(
                PowerId.DIVINITY,
                List.of(
                        item("Mi4PEA0GDQMAaT4/OzYWTwAmEQUCEQ=="),
                        item("Mi4PEA0GDQMAaS0/IzcefjAhPgAAEBUMGjQ="),
                        item("Mi4PEA0GDQMAaSo4PjcfRQ=="),
                        item("Mi4PEA0GDQMAaTs1NjEcTw==")
                ),
                List.of(
                        reveal("GCgNEU4ABAQAczo4MjMHUn8zCRBOEx4EAjZ1cCA9AU9/JA0aHRFMERtzLTgychtEPjUVWQ=="),
                        reveal("HmcVGhoRAUUAOzgkdyIGTTM0QQEGEUwWGyY1cDUzEEp/IRMaA1QIABUnMXckchdOMDVN"),
                        reveal("HmcDGg8GCEUbNXkgOzMdSixnABsKVAUXGz15JDhyB1QtKUEBBhFMBxgyPTV7"),
                        reveal("HmcSBQcGCUUbNXk8PjUbVX8zCRQaVA8EGD8qcCM6FgE5JggBBhIZCVQ7Nj0yfA==")
                )
        )),
        java.util.Map.entry(PowerId.GOAT, new GauntletCopyRecipe(
                PowerId.GOAT,
                List.of(
                        item("Mi4PEA0GDQMAaSsxNTAaVQAhDhoa"),
                        item("Mi4PEA0GDQMAaSolMDMB"),
                        item("Mi4PEA0GDQMAaSk/IzscTw=="),
                        item("Mi4PEA0GDQMAaTw8LiYBQA==")
                ),
                List.of(
                        reveal("HmcJFBwRSxZUNTY/I3IfVDwsGFULGgMQEzt5JDhyHFQrNRQbThINERF/"),
                        reveal("DDAEEBpUGw0dJzxwNCAKUismDQZOAAQEAHM7JSU8U1U3IkEXAhsDAVQ/MDsychVILSJN"),
                        reveal("HmcFBw8BCw0AczA+dzUfQCw0QQEGFRhFFzIrIj43AAEmKBRVARpMERw2eSc+PBcN"),
                        reveal("HikFVQIRDREcNitwIDsdRixnBxocVBgNEXM8PjM+FlIsa0EQAwQYHFQgMil5")
                )
        )),
        java.util.Map.entry(PowerId.TIME_WARPER, new GauntletCopyRecipe(
                PowerId.TIME_WARPER,
                List.of(
                        item("Mi4PEA0GDQMAaTo4OCAGUgAhEwAHAA=="),
                        item("Mi4PEA0GDQMAaTw+Mw0BTjs="),
                        item("Mi4PEA0GDQMAaT48PiEHRC0uDxIxGQkJGz0GIzs7EEQ="),
                        item("Mi4PEA0GDQMAaTw+MzcBfjo+BA==")
                ),
                List.of(
                        reveal("HmcHBxsdGEUAOzgkdyEdQC80QQwBAUwHFTAycCM9U1Y3IhMQTg0DEFQgLT84Nl8="),
                        reveal("HmcTGgpUAwNUNjc0ej4aRjczQQEGFRhFFzwsPiMhU1U3IkEFDwcfDBo0eTg4JwEN"),
                        reveal("HmcMEAIbAkUDITggJzcXATYpQRIHGAgAEHMtOTo3Xw=="),
                        reveal("HilBEBcRTBEcMi1wJzcWUyxnFR0cGxkCHHMtODJyBE4tKwVSHVQYDR09eSM8Ox0P")
                )
        )),
        java.util.Map.entry(PowerId.GAMBIT, new GauntletCopyRecipe(
                PowerId.GAMBIT,
                List.of(
                        item("Mi4PEA0GDQMAaTw+MzcBfi8iAAcC"),
                        item("Mi4PEA0GDQMAaTo4OCAGUgAhEwAHAA=="),
                        item("Mi4PEA0GDQMAaTYyJDsXSD4p"),
                        item("Mi4PEA0GDQMAaTw+Mw0BTjs=")
                ),
                List.of(
                        reveal("HmcREA8GAEUbNXkkPzdTRDEjQQEBVB8RESN5MjImBEQ6KUEXHBENERwgdQ=="),
                        reveal("HmcHBxsdGEUAOzgkdzYBQDg0QQwBAUwHFTAycCM9U1Y3IhMQTg0DEFQ1PDw7fg=="),
                        reveal("HSsAFgVUCwkVICpwIzoSVX8lCBsKB0wEVDssPjAgCgEvKBMBDxhLFlQ+OCd7"),
                        reveal("HmcTGgpUAwNUNjc0ej4aRjczQQEBVAEEBjh5JD83U0gxagMQGgMJABp9")
                )
        )),
        java.util.Map.entry(PowerId.PUNCH, new GauntletCopyRecipe(
                PowerId.PUNCH,
                List.of(
                        item("Mi4PEA0GDQMAaT05Nj8cTzs="),
                        item("Mi4PEA0GDQMAaTAiODwsQzMoAh4="),
                        item("Mi4PEA0GDQMAaTg+ITsf"),
                        item("Mi4PEA0GDQMAaTc1IzoWUzYzBCoHGgsKAA==")
                ),
                List.of(
                        reveal("DDMOGwtUAwNUJzE1dzYWRC9rQRYBGAhFFT09cCI8Ckg6KwUcABNA"),
                        reveal("HmcDGQEXB0UbNXk5JT0dATs1AAIAVAoXGz55JD83U0cqNQ8UDRFLFlQxKzU2JhsN"),
                        reveal("HmcDGQEXB0UDOzwiMnIeRCsmDVUHB0wWHDIpNTNyEk87ZwMHAR8JC1g="),
                        reveal("HikFVR0XHgQEczY2dzMdQjYiDwFOEAkHBjoqfHcmFkwvIhMQClQFC1Q1MCIyfA==")
                )
        )),
        java.util.Map.entry(PowerId.POSEIDON, new GauntletCopyRecipe(
                PowerId.POSEIDON,
                List.of(
                        item("Mi4PEA0GDQMAaSkiPiEeQC0uDxAxBwQEBjc="),
                        item("Mi4PEA0GDQMAaTE1NiAHfjAhPgEGETMWETI="),
                        item("Mi4PEA0GDQMAaTcxIiYaTSo0PgYGEQAJ"),
                        item("Mi4PEA0GDQMAaS4xIzcBfj0yAh4LAA==")
                ),
                List.of(
                        reveal("DC8ABwoHTAoSczhwMyAcVjEiBVUeFQAEFzZ1cDAgFkQxZwAbClQPChg3dQ=="),
                        reveal("HmcLEBkRAEUAOzgkdzAWQCs0QQIHAARFADs8cDgxFkAxYBJVAQMCRQQmNSMyfg=="),
                        reveal("DC8EGQIHTBEcMi1wIDoaUi8iE1UPVAgAFTd5IzY7H04tYBJVHRsCAlg="),
                        reveal("HmcRFAcYTBEcMi1wNDMBUzYiElUaHAlFADo9NXc7B1I6Kwdb")
                )
        )),
        java.util.Map.entry(PowerId.SHADOW_ARCHER, new GauntletCopyRecipe(
                PowerId.SHADOW_ARCHER,
                List.of(
                        item("Mi4PEA0GDQMAaTs/IA=="),
                        item("Mi4PEA0GDQMAaTgiJT0E"),
                        item("Mi4PEA0GDQMAaSogMjEHUz4rPhQcBgMS"),
                        item("Mi4PEA0GDQMAaS05JyIWRQAmEwcBAw==")
                ),
                List.of(
                        reveal("HmcDGhlUAwNUIDExMz0EASsvAAFOGgkTESF5NyU9BFJ/MAQUHA1A"),
                        reveal("HmcSHQ8SGEUbNXk2OzcHQjdnABsKVAoJHT0tcCM9U0c2KQVVGhwJRRkyKzt7"),
                        reveal("HilBFBwGAxJUJzExI3IUTTAwElUZHRgNVDQxPyQmH1h/KwgSBgBA"),
                        reveal("HikFVR4bBRYbPXk7PiEARDtnFAUBGkwRHDZ5MSUgHFY3IgARQA==")
                )
        )),
        java.util.Map.entry(PowerId.BOOTS_SKY, new GauntletCopyRecipe(
                PowerId.BOOTS_SKY,
                List.of(
                        item("Mi4PEA0GDQMAaTw8LiYBQA=="),
                        item("Mi4PEA0GDQMAaT81NiYbRC0="),
                        item("Mi4PEA0GDQMAaT85JTcETi0sPgcBFwcAAA=="),
                        item("Mi4PEA0GDQMAaSk4NjwHTjIYDBADFh4EGjY=")
                ),
                List.of(
                        reveal("CC4PEh1UGAoGPXk2JT0eASsvBFULGghFEjwrcCM6FgE6KQUZCwcfRRM/MDQyfg=="),
                        reveal("HmcHEA8ABAAGczU5MDoHAT40QRROFgUXEHQqcDszAFV/JRMQDwAESQ=="),
                        reveal("HmcTGg0fCRFUJzZwNDMBUyZnGBobVBgNBjwsNz9yB0k6ZwIZAQEIFlg="),
                        reveal("HikFVQMRAQcGMjc1dyEYSDFnFR0PAEwOETYpI3crHFR/Jg0aCABC")
                )
        )),
        java.util.Map.entry(PowerId.DELETION, new GauntletCopyRecipe(
                PowerId.DELETION,
                List.of(
                        item("Mi4PEA0GDQMAaSokPjEY"),
                        item("Mi4PEA0GDQMAaT88PjwHfj4pBSodAAkAGA=="),
                        item("Mi4PEA0GDQMAaS0+Iw=="),
                        item("Mi4PEA0GDQMAaTg+ITsf")
                ),
                List.of(
                        reveal("HmcDFBwRTAcGMjczP35TVTciQQYDFQAJESAtcDg0U1Y6JhEaAAdA"),
                        reveal("HmcSBQ8GB0UAPHkjMiZTVTciQQIGGwAAVCQ2Ijs2U0A9KwAPC1g="),
                        reveal("HmcDGQEXB0UbNXkgOCUXRC1nFR0PAEwRETIrI3cmG0R/IgAHGhxMBAQyKyR7"),
                        reveal("HikFVQ8aTAQaJTA8dyYbQCtnFBsKGwkWVCQxMSNyBEAsZwwUChFC")
                )
        )),
        java.util.Map.entry(PowerId.FIRE_GOD, new GauntletCopyRecipe(
                PowerId.FIRE_GOD,
                List.of(
                        item("Mi4PEA0GDQMAaTs8NigWfi0oBQ=="),
                        item("Mi4PEA0GDQMAaTQxMD8Sfjw1BBQD"),
                        item("Mi4PEA0GDQMAaT85JTcsQjcmExIL"),
                        item("Mi4PEA0GDQMAaTc1IzoWUy0mAh4=")
                ),
                List.of(
                        reveal("HmcTGgpUAwNUNTAiMnIHTi0pQRMcGwFFADs8cDEnAU8+JARSHVQEABUhLXw="),
                        reveal("HDUEFANUGA0VJ3kyIiAdUn8wCAEGVBgNEXM3NSM6FlN4NEEaGRpMDREyLXw="),
                        reveal("HmcCHQ8GCwBUPD9wMT4STDpnFRpOHBkXGHM4JHcrHFQtZwcaCwdA"),
                        reveal("HikFVR0AAwsRcy04NiZTQyo1DwZOEgMXESU8Inc7HQErLwRVChUeDlo=")
                )
        )),
        java.util.Map.entry(PowerId.ICE_EMPEROR, new GauntletCopyRecipe(
                PowerId.ICE_EMPEROR,
                List.of(
                        item("Mi4PEA0GDQMAaSkxNDkWRQAuAhA="),
                        item("Mi4PEA0GDQMAaTs8IjcsSDwi"),
                        item("Mi4PEA0GDQMAaSo+OCURQDMr"),
                        item("Mi4PEA0GDQMAaTAzMg==")
                ),
                List.of(
                        reveal("FiQEVR4VDw4RN3k4NiAXAT40QQYaGwIAVDI3NHcxHE07ZwAGTgAEAFQ0KzEhN18="),
                        reveal("FiQEVQoRCRURIXkjIzsfTXNnAxkbEUwEB3MtODJyEkMmNBJZ"),
                        reveal("HmcDFAIYTAoScyo+OCVTVTBnAxkHGghFFT09cCM9U0I3Lg0ZQg=="),
                        reveal("HikFVQcXCUUAOzgkdzEBQDwsElUMEQIAFScxcCM6FgEoIggSBgBC")
                )
        )),
        java.util.Map.entry(PowerId.THOR, new GauntletCopyRecipe(
                PowerId.THOR,
                List.of(
                        item("Mi4PEA0GDQMAaTU5MDoHTzYpBiocGwg="),
                        item("Mi4PEA0GDQMAaTo/JyIWUwAuDxIBAA=="),
                        item("Mi4PEA0GDQMAaTw+NDoSTysiBSoMGwMO"),
                        item("Mi4PEA0GDQMAaS0iPjYWTys=")
                ),
                List.of(
                        reveal("HmcTGgpUAwNUMDYgJzcBASsoQRYPGABFADs8cCQmHFMyZwUaGRpA"),
                        reveal("HilBHAATAxFUPD9wJTcXDDgoDRFOEB4EAz15NiU9HgErLwRVCxUeERx/"),
                        reveal("HmcDGgEfTBEcMi1wPz0fRSxnFR0LVAAMEzstPj48FAYsZw4CAFQaCh0wPHw="),
                        reveal("HikFVQ9UHxURMitwIzoSVX80FQcHHwkWVCQwJD9yB0kqKQUQHFMfRQMhOCQ/fA==")
                )
        )),
        java.util.Map.entry(PowerId.FALLOUT_WARRIOR, new GauntletCopyRecipe(
                PowerId.FALLOUT_WARRIOR,
                List.of(
                        item("Mi4PEA0GDQMAaSs/IyYWTwAhDRAdHA=="),
                        item("Mi4PEA0GDQMAaSogPjYWUwAiGBA="),
                        item("Mi4PEA0GDQMAaT4lOSIcVjsiEw=="),
                        item("Mi4PEA0GDQMAaSk4NjwHTjIYDBADFh4EGjY=")
                ),
                List.of(
                        reveal("GSsEBgZUGA0VJ3knNj4YUn8mBwELBkwRHDZ5IzgnHwE3JhJVCBgJAVg="),
                        reveal("HilBEBcRTBEcMi1wJCIaTyxnFhwaHEwVGzoqPzk3FwE7NQQUAwdA"),
                        reveal("DygWEQsGTBEcMi1wIzcSUyxnFR0LVBsKBj89cDYiElMraw=="),
                        reveal("HikFVQMRAQcGMjc1dyYbQCtnBQcHEhgWVDw3cDM3EkVyJggHTgMFCxAgdw==")
                )
        )),
        java.util.Map.entry(PowerId.SPIDEY, new GauntletCopyRecipe(
                PowerId.SPIDEY,
                List.of(
                        item("Mi4PEA0GDQMAaSokJTsdRg=="),
                        item("Mi4PEA0GDQMAaTo/NSUWQw=="),
                        item("Mi4PEA0GDQMAaSogPjYWUwAiGBA="),
                        item("Mi4PEA0GDQMAaT81JT8WTysiBSodBAUBESEGNS43")
                ),
                List.of(
                        reveal("DC4NHk4HHBAaczspdzcaRjczTBkLEwsAEHMxJTkmFlMsZwgbTgAEAFQ3OCI8fg=="),
                        reveal("HmcWEAxUGApUIDcxJTdTVTciQQAAAw0XDXMpIjIrXw=="),
                        reveal("HilBEBcRTBEcMi1wMD4WQDI0QQIHAARFAjY3Pzo9BlJ/LwABC1g="),
                        reveal("HikFVQ9UDhcRJHkkPzMHASswCAYaB0wRHDZ5Iyc7F0QtYBJVCR0KEVo=")
                )
        )),
        java.util.Map.entry(PowerId.SPIRIT_CHANNELER, new GauntletCopyRecipe(
                PowerId.SPIRIT_CHANNELER,
                List.of(
                        item("Mi4PEA0GDQMAaTs/OTc="),
                        item("Mi4PEA0GDQMAaS0/IzcefjAhPgAAEBUMGjQ="),
                        item("Mi4PEA0GDQMAaSo/Ij4sUj4pBQ=="),
                        item("Mi4PEA0GDQMAaT44NiEHfisiAAc=")
                ),
                List.of(
                        reveal("HSgPEE4bCkUAOzxwMzcSRX8zDlUMHQIBVCcxNXchA0gtLhVVCBUfEVg="),
                        reveal("HmcCHQ8GAUUAOzgkdzESTTM0QQEGEUwBESM4IiM3FwE9JgIeThwDCBF/"),
                        reveal("DCYPEU4ABAQAczE/OzYAASsvBFUdGxkJB3M2NncmG0R/Kw4GGlg="),
                        reveal("HikFVQ9UGAAVIXknMiIHATk1DhhOFUwCHDwqJHAhU04oKUEQFxFC")
                )
        )),
        java.util.Map.entry(PowerId.ILLUSIONIST, new GauntletCopyRecipe(
                PowerId.ILLUSIONIST,
                List.of(
                        item("Mi4PEA0GDQMAaSklJSIfRAAjGBA="),
                        item("Mi4PEA0GDQMAaTw+Mw0AVTApBA=="),
                        item("Mi4PEA0GDQMAaTo4OCAGUgAhEwAHAA=="),
                        item("Mi4PEA0GDQMAaTA+PA0AQDw=")
                ),
                List.of(
                        reveal("DzITBQIRTAQHczhwITcaTX8jExQZGkwKAjYrcDo9AVU+K0EQFxEfSQ=="),
                        reveal("DDMOGwtUChcbPnkkPzdTRDEjQQIGER4AVCE8MTs7B1h/JQQbCgdA"),
                        reveal("HmcHBxsdGEUAOzgkdyEfSC80QRcLABsAET15Pzk3U1EzJgIQThUCAVQnMTV3PBZZK2s="),
                        reveal("HikFVQcaB0UWPzgzPHISUn8mQQEcHQ8OByc8InAhU002Ik8=")
                )
        )),
        java.util.Map.entry(PowerId.KITSUNE, new GauntletCopyRecipe(
                PowerId.KITSUNE,
                List.of(
                        item("Mi4PEA0GDQMAaSonMjcHfj0iEwcHER8="),
                        item("Mi4PEA0GDQMAaT48OCUsQzo1ExwLBw=="),
                        item("Mi4PEA0GDQMAaTggJz4W"),
                        item("Mi4PEA0GDQMAaSsxNTAaVQ==")
                ),
                List.of(
                        reveal("DSIFVQwRHhcdNipwJCUWRCtnAAZOFUwDGyt+I3c0GlMsM0EeBwcfSQ=="),
                        reveal("HSITBwcRH0UAOzgkdzUfTihnCBtOAAQAVDA4JjIgHQYsZwUUHB9A"),
                        reveal("HmcSHAMEAABUNSslPiZTVTBnEh0PBglFAzotOHczU0ctLgQbClg="),
                        reveal("HikFVQ9UBAQGNnkjIDsVVX8mElUaHAlFEjwhdyRyF0AxJARb")
                )
        ))
    );

    public static GauntletCopyRecipe get(PowerId power) {
        return RECIPES.get(power);
    }
}
