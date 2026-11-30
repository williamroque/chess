package ui.terminal;

import client.communication.ServerFacade;
import ui.state.AuthState;
import ui.state.GameState;
import ui.exceptions.InvalidCommandException;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class REPLTerminalView extends TerminalView {
    ServerFacade facade;

    protected AuthState authState;
    protected GameState gameState;

    HashMap<String, CommandEntry> commands;

    protected boolean isConfirming = false;
    protected Runnable confirmCallback = null;

    protected record CommandEntry (
            Consumer<List<String>> callback,
            BooleanSupplier condition
    ) {}

    protected record REPLLine (
            String content,
            TerminalBuffer.Decoration decoration
    ) {}

    protected final ArrayList<REPLLine> replLines;

    public REPLTerminalView(TerminalViewManager manager, ServerFacade facade, AuthState authState, GameState gameState) {
        super(manager);

        this.facade = facade;
        this.authState = authState;
        this.gameState = gameState;

        commands = new HashMap<>();
        replLines = new ArrayList<>();

        initializeCommands();
    }

    protected void registerCommand(String command, Consumer<List<String>> callback, BooleanSupplier condition) {
        commands.put(command, new CommandEntry(callback, condition));
    }

    protected void initializeCommands() { }

    private void parseCommand(String command) throws InvalidCommandException {
        command = command.toLowerCase().trim();

        if (isConfirming) {
            if (command.equals("y")) {
                 if (confirmCallback != null) {
                     confirmCallback.run();
                 }
                isConfirming = false;
            } else if (command.equals("n")) {
                isConfirming = false;
            } else {
                showError("Answer should be y/n.");
            }

            return;
        }

        List<String> commandParts = List.of(command.split(" "));
        String commandBase = commandParts.getFirst();

        CommandEntry entry = commands.get(commandBase);

        if (entry != null && entry.condition().getAsBoolean()) {
            entry.callback().accept(commandParts.subList(1, commandParts.size()));
        } else {
            throw new InvalidCommandException("Invalid command.");
        }
    }

    public void showError(String message) {
        addLine(
                message,
                new TerminalBuffer.Decoration(
                        null,
                        TerminalBuffer.Color.MAGENTA,
                        TerminalBuffer.Style.BOLD,
                        0
                )
        );
    }

    public void showSuccess(String message) {
        addLine(
                message,
                new TerminalBuffer.Decoration(
                        null,
                        TerminalBuffer.Color.BLUE,
                        TerminalBuffer.Style.BOLD,
                        0
                )
        );
    }

    public void showNeutral(String message) {
        addLine(
                message,
                new TerminalBuffer.Decoration(
                        null,
                        null,
                        null,
                        0
                )
        );
    }

    public void confirm(String message, Runnable callback) {
        addLine(
                message,
                new TerminalBuffer.Decoration(
                        null,
                        null,
                        null,
                        0
                )
        );
        isConfirming = true;
        confirmCallback = callback;
    }

    protected void renderLines(ArrayList<REPLLine> lines, TerminalBuffer buffer) {
        buffer.clearBuffer();

        int height = buffer.getSize()[1];
        int limit = Math.min(lines.size(), height);
        List<REPLLine> visibleLines = lines.subList(lines.size() - limit, lines.size());

        int[] cursorPosition = {0, 0};

        for (int i = 0; i < visibleLines.size(); i++) {
            REPLLine line = visibleLines.get(i);
            String content = line.content();

            int pipeIndex = content.indexOf('|');
            if (pipeIndex > -1) {
                cursorPosition[0] = i;
                cursorPosition[1] = pipeIndex;

                content = content.replace("|", "");
            }
            buffer.writeToBuffer(i, 0, content, line.decoration());
        }

        buffer.render();

        int[] anchor = buffer.getAnchor();
        moveCursor(
                anchor[0] + cursorPosition[0],
                anchor[1] + cursorPosition[1]
        );
    }

    protected void addLine(String content, TerminalBuffer.Decoration decoration) {
        replLines.add(new REPLLine(content, decoration));
    }

    private void appendLine(int index, String content, TerminalBuffer.Decoration decoration) {
        REPLLine line = replLines.get(index);
        replLines.set(index, new REPLLine(
                line.content() + content,
                decoration
        ));
    }

    protected record HelpTableRow(
            String command,
            List<String> parameters,
            String description
    ) {}

    protected void addHelpTable(List<HelpTableRow> rows) {
        TerminalBuffer.Decoration header = new TerminalBuffer.Decoration(
                null,
                TerminalBuffer.Color.WHITE,
                null,
                0
        );
        TerminalBuffer.Decoration divider = new TerminalBuffer.Decoration(
                null,
                TerminalBuffer.Color.DARK_GREY,
                TerminalBuffer.Style.FAINT,
                0
        );
        TerminalBuffer.Decoration body = new TerminalBuffer.Decoration(
                null,
                TerminalBuffer.Color.BLUE,
                null,
                0
        );

        ArrayList<REPLLine> lines = new ArrayList<>();
        lines.add(new REPLLine("", body));
        lines.add(new REPLLine("♟  COMMANDS & USAGE", header));
        lines.add(new REPLLine("────────────────────────────────────────────────────────────", divider));

        for (HelpTableRow row : rows) {
            lines.add(new REPLLine(
                    String.format("%-10s", row.command)
                    + String.format("%-25s", String.join(" ", row.parameters))
                    + row.description,
                    body
            ));
        }

        lines.add(new REPLLine(" ", body));

        replLines.addAll(lines);
    }

    protected void render() {}

    @Override
    protected void eventLoop() {
        Scanner scanner = new Scanner(System.in);

        while (mounted) {
            String loginIndicator = authState.getAuth() == null
                    ? "[Logged out] ♟ ❯"
                    : "[" + authState.getAuth().username() + "] ♚ ❯";

            addLine(
                    loginIndicator + " |",
                    new TerminalBuffer.Decoration(
                            null,
                            null,
                            TerminalBuffer.Style.FAINT,
                            0
                    )
            );

            int lineIndex = replLines.size() - 1;

            clearView();
            render();

            if (!scanner.hasNextLine()) {
                break;
            }

            String line = scanner.nextLine();
            appendLine(
                    lineIndex,
                    line,
                    new TerminalBuffer.Decoration(
                            null,
                            null,
                            TerminalBuffer.Style.FAINT,
                            0
                    )
            );

            try {
                parseCommand(line);
            } catch (InvalidCommandException _) {
                showError("Unknown command or invalid usage: `"
                        + line.split(" ")[0]
                        + "`. Type `help` to get a list of possible commands.");
            }
        }
    }
}
