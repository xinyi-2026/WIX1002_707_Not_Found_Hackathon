
document.querySelectorAll('.profile-logout-link').forEach(link => {
  link.addEventListener('click', event => {
    event.preventDefault();

    // Clear customer session
    localStorage.removeItem('smartbiteStudentUser');
    localStorage.removeItem('smartbiteStudentLoggedIn');

    // Clear owner session
    localStorage.removeItem('smartbiteStaffUser');
    localStorage.removeItem('smartbiteStaffLoggedIn');

    // Clear unfinished checkout information
    localStorage.removeItem('smartbiteOrderDraft');

    // Preserve user-specific carts
    window.location.replace('index.html');
  });
});
