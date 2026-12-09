public enum Alphabet {
    AZSMALL("abcdefghijklmnopqrstuvwxyz"),
    AZLARGE("ABCDEFGHIJKLMNOPQRSTUVWXYZ"),
    NUMBERS("0123456789"),
    SPECIAL("`!@#$%^&()-_=+[]{}|;:',.<>/?~`");//'*' excluded as it is the designated masking

    private final String selectedAlphabet;

    Alphabet(String selectedAlphabet) {
        this.selectedAlphabet=selectedAlphabet;
    }

    public String getAlphabet(){
        return selectedAlphabet;
    }
}
