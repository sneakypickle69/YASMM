package com.daniel.components.console;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

public enum ConsoleMessageType {
	WARNING("^(?:\\[[^]]*] ?)*\\[[^]]*WARN].*"),
	CHAT(Constants.HEADER + "(\\[Not Secure] )?(<[^>]+> |\\[Server] |\\* ).*"),
	JOIN_LEAVE(Constants.HEADER + Constants.PLAYER + "(\\(formerly known as [^)]*\\) )?(joined|left) the game$"),
	ACHIEVEMENT(Constants.HEADER + Constants.PLAYER + "has (just earned the achievement|made the advancement|completed the challenge|reached the goal) .*"),
	DEATH(Constants.HEADER + Constants.PLAYER + "(was (slain|shot|pummeled|pricked|blown up|killed|impaled|squashed|squished|skewered|burn|struck by|frozen|stung|"
			+ "obliterated|fireballed|poked|doomed|roasted|smashed|speared|too soft)|walked into|drowned|experienced kinetic|blew up|hit the ground|fell |went up in|"
			+ "went off with|burned to|tried to swim in|discovered the floor|froze to|starved|suffocated|left the confines|withered|died|didn't want to live).*"),
	RCON("^\\[[^]]*] \\[RCON Client [^]]*].*|" + Constants.HEADER + "\\[Rcon[:\\]].*"),
	OTHER(".*");

	private final Pattern pattern;

	ConsoleMessageType(String pattern) {
		this.pattern = Pattern.compile(pattern);
	}

	public static ConsoleMessageType of(String line) {
		return Arrays.stream(values())
				.filter(type -> type.pattern.matcher(line).matches())
				.findFirst()
				.orElse(OTHER);
	}

	public String getClassName() {
		return "server-console-" + name().toLowerCase(Locale.ROOT).replace('_', '-');
	}

	private static class Constants {
		private static final String HEADER = "^(?:\\[[^]]*] ?)+: ";
		private static final String PLAYER = "[.*]?\\w{1,16} ";
	}
}
