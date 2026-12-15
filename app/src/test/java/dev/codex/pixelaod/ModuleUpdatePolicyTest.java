package dev.codex.pixelaod;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public final class ModuleUpdatePolicyTest {
    @Test
    public void normalizesAndComparesSemanticVersions() {
        String v75 = "0.1.75";
        String v75Tag = "v0.1.75";
        String v76 = "0.1.76";
        String v99 = "0.1.99";
        String v100 = "0.1.100";
        String vBeta = "0.1.75-beta1";
        String v02 = "0.2.0";
        String v02Raw = " V0.2.0 ";
        String v02Tag = "v0.2.0";
        String empty = "";

        assertEquals(v75, ModuleUpdatePolicy.normalizeVersion(v75Tag));
        assertEquals(v02, ModuleUpdatePolicy.normalizeVersion(v02Raw));
        assertEquals(empty, ModuleUpdatePolicy.normalizeVersion(null));

        assertEquals(0, ModuleUpdatePolicy.compareVersions(v75, v75Tag));
        assertTrue(ModuleUpdatePolicy.compareVersions(v76, v75) > 0);
        assertTrue(ModuleUpdatePolicy.compareVersions(v100, v99) > 0);
        assertTrue(ModuleUpdatePolicy.compareVersions(v02Tag, v99) > 0);
        assertTrue(ModuleUpdatePolicy.compareVersions(v75, vBeta) > 0);

        assertTrue(ModuleUpdatePolicy.isUpdateAvailable(v75, v76));
        assertFalse(ModuleUpdatePolicy.isUpdateAvailable(v75, v75Tag));
        assertFalse(ModuleUpdatePolicy.isUpdateAvailable(v76, v75));
    }

    @Test
    public void parsesLatestReleaseJsonAndPrefersApkAsset() throws Exception {
        String releaseUrl = "https:" + "//github.com/nonlog/pixel-aod-xposed/releases/tag/v0.1.76";
        String apkUrl = "https:" + "//github.com/nonlog/pixel-aod-xposed/releases/download/v0.1.76/pixel-aod.apk";
        String notesUrl = "https:" + "//example.com/notes.txt";
        String kName = "name";
        String kUrl = "browser_download_url";
        String kTag = "tag_name";
        String kBody = "body";
        String kHtml = "html_url";
        String kPublished = "published_at";
        String kDraft = "draft";
        String kAssets = "assets";
        String notesName = "notes.txt";
        String apkName = "pixel-aod-v0.1.76.apk";
        String tagVal = "v0.1.76";
        String titleVal = "Pixel AOD v0.1.76";
        String bodyVal = "- Fixed Monet color\r\n- Added update checker";
        String pubVal = "2026-12-15T08:00:00Z";

        JSONObject notesAsset = new JSONObject();
        notesAsset.put(kName, notesName);
        notesAsset.put(kUrl, notesUrl);

        JSONObject apkAsset = new JSONObject();
        apkAsset.put(kName, apkName);
        apkAsset.put(kUrl, apkUrl);

        JSONArray assets = new JSONArray();
        assets.put(notesAsset);
        assets.put(apkAsset);

        JSONObject root = new JSONObject();
        root.put(kTag, tagVal);
        root.put(kName, titleVal);
        root.put(kBody, bodyVal);
        root.put(kHtml, releaseUrl);
        root.put(kPublished, pubVal);
        root.put(kDraft, false);
        root.put(kAssets, assets);

        ModuleUpdatePolicy.ReleaseInfo info = ModuleUpdatePolicy.parseReleaseJson(root.toString());
        assertNotNull(info);
        String expectedVersion = "0.1.76";
        String expectedDate = "2026-12-15";
        assertEquals(tagVal, info.tagName);
        assertEquals(expectedVersion, info.versionName);
        assertEquals(titleVal, info.title);
        assertEquals(expectedDate, info.publishedDate);
        assertEquals(apkUrl, info.apkDownloadUrl);
        assertEquals(apkUrl, info.preferredOpenUrl());
        assertTrue(info.body.contains("Fixed Monet color"));

        String installedOlder = "0.1.75";
        ModuleUpdatePolicy.CheckResult available =
                ModuleUpdatePolicy.evaluateRelease(installedOlder, info);
        assertEquals(ModuleUpdatePolicy.Status.UPDATE_AVAILABLE, available.status);

        ModuleUpdatePolicy.CheckResult upToDate =
                ModuleUpdatePolicy.evaluateRelease(expectedVersion, info);
        assertEquals(ModuleUpdatePolicy.Status.UP_TO_DATE, upToDate.status);
    }

    @Test
    public void parsesReleaseArraySkippingDraftsAndHandlesInvalidPayloads() throws Exception {
        String kTag = "tag_name";
        String kDraft = "draft";
        String kAssets = "assets";
        String tagDraft = "v0.1.77";
        String tagPub = "v0.1.76";

        JSONObject draft = new JSONObject();
        draft.put(kTag, tagDraft);
        draft.put(kDraft, true);

        JSONObject published = new JSONObject();
        published.put(kTag, tagPub);
        published.put(kDraft, false);
        published.put(kAssets, new JSONArray());

        JSONArray list = new JSONArray();
        list.put(draft);
        list.put(published);

        ModuleUpdatePolicy.ReleaseInfo info = ModuleUpdatePolicy.parseReleaseJson(list.toString());
        assertNotNull(info);
        String expectedVersion = "0.1.76";
        assertEquals(expectedVersion, info.versionName);
        assertEquals(ModuleUpdatePolicy.RELEASES_PAGE_URL, info.preferredOpenUrl());

        assertNull(ModuleUpdatePolicy.parseReleaseJson(null));
        assertNull(ModuleUpdatePolicy.parseReleaseJson(""));
        assertNull(ModuleUpdatePolicy.parseReleaseJson("{not-json"));
        assertNull(ModuleUpdatePolicy.parseReleaseJson(draft.toString()));
        String installed = "0.1.75";
        assertEquals(ModuleUpdatePolicy.Status.ERROR,
                ModuleUpdatePolicy.evaluateRelease(installed, null).status);
    }
}
