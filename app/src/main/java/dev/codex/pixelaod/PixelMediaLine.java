package dev.codex.pixelaod;

final class PixelMediaLine {
    final String title;
    final String artist;

    private PixelMediaLine(String title, String artist) {
        this.title = title;
        this.artist = artist;
    }

    static PixelMediaLine of(CharSequence title, CharSequence artist) {
        String resolvedTitle = title == null ? "" : title.toString();
        String resolvedArtist = artist == null ? "" : artist.toString();
        if (resolvedTitle.equals(resolvedArtist)) {
            resolvedArtist = "";
        }
        return new PixelMediaLine(resolvedTitle, resolvedArtist);
    }

    boolean isEmpty() {
        return title.isEmpty();
    }

    String signature() {
        return artist.isEmpty() ? title : title + " - " + artist;
    }
}
