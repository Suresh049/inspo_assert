Module	Field Name	Required	Min Len	Max Len	Allowed Chars	Not Allowed	Unique Scope	Pattern / Format	Notes

Attribute Definition	Attribute Code	Yes	2	30	UPPERCASE, digits, underscore	Lowercase, spaces, special chars	Global	UPPER_SNAKE_CASE	e.g. WEIGHT_KG
Attribute Definition	Display Name	Yes	2	100	Letters, numbers, space (internal)	Leading/trailing spaces	Global – case-insensitive		
Attribute Definition	Description	No	0	500	Any printable char	–	–		Optional
Attribute Definition	Asset Type	Yes	–	–	Dropdown – Active Asset type	Inactive Asset type; asset type of wrong type; empty	–		
Attribute Definition	Asset Category	Yes	–	–	Dropdown – Active categories filtered by Asset Type	Inactive categories; categories of wrong type; empty	–	Cascade dropdown (Asset Type → Category)	Drives which attributes, inspection questions, and contract types apply. Wrong category = wrong maintenance checklist.
Attribute Definition	Data Type	Yes	–	–	Dropdown (TEXT, NUMBER, DATE, BOOLEAN)	–	–		Required selection
Attribute Definition	Unit	No	0	20	Letters, numbers, /	Special chars	–		e.g. kg, m/s
Attribute Definition	Sort Order	Yes	0	–	Non-negative integer	Negative numbers, letters	–	Integer ≥ 0	Default 0
Attribute Definition	Status	Yes	–	–	Dropdown (Active/Inactive)	–	–		Inactive hides from dropdowns