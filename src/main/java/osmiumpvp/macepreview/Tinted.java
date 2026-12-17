package osmiumpvp.macepreview;

//? if >=1.21.2 {
/** On every living entity's render state: the overlay Mace Preview wants it drawn with, 0 for none. */
public interface Tinted {
	int osmiumpvp$overlay();

	void osmiumpvp$setOverlay(int overlay);
}
//?}
