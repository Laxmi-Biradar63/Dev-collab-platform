const API_URL = '/api';

let allUsers = [];
let currentUser = null;
let currentChatUserId = null;
let chatRefreshInterval = null;

// Auth Guard
const userStr = localStorage.getItem('currentUser');
if (!userStr) {
    window.location.href = 'login.html';
} else {
    currentUser = JSON.parse(userStr);
}

// DOM Elements
const btnPostProject = document.getElementById('btn-post-project');
const modalProject = document.getElementById('modal-project');
const closeProjectModal = document.getElementById('close-project-modal');
const formProject = document.getElementById('form-project');
const projectsContainer = document.getElementById('projects-container');
const matchesContainer = document.getElementById('matches-container');

// New Messaging DOM Elements
const navUsername = document.getElementById('nav-username');
const navInbox = document.getElementById('nav-inbox');
const inboxBadge = document.getElementById('inbox-badge');
const modalInbox = document.getElementById('modal-inbox');
const closeInboxModal = document.getElementById('close-inbox-modal');
const conversationsList = document.getElementById('conversations-list');
const chatArea = document.getElementById('chat-area');
const chatEmpty = document.getElementById('chat-empty');
const chatMessages = document.getElementById('chat-messages');
const chatInput = document.getElementById('chat-input');
const btnSendMessage = document.getElementById('btn-send-message');
const chatWithName = document.getElementById('chat-with-name');

if(currentUser) {
    navUsername.textContent = `Hi, ${currentUser.name}`;
}

// Event Listeners for Modals
btnPostProject.addEventListener('click', () => modalProject.classList.add('active'));
closeProjectModal.addEventListener('click', () => modalProject.classList.remove('active'));

navInbox.addEventListener('click', () => {
    modalInbox.classList.add('active');
    loadConversations();
});
closeInboxModal.addEventListener('click', () => modalInbox.classList.remove('active'));

window.addEventListener('click', (e) => {
    if (e.target === modalProject) modalProject.classList.remove('active');
    if (e.target === modalInbox) modalInbox.classList.remove('active');
});

// Load Users
async function loadUsers() {
    try {
        const response = await fetch(`${API_URL}/users`);
        allUsers = await response.json();
        if(currentUser) {
            checkUnreadMessages();
            if(chatRefreshInterval) clearInterval(chatRefreshInterval);
            chatRefreshInterval = setInterval(checkUnreadMessages, 5000);
        }
    } catch (e) {
        console.error('Failed to load users');
    }
}

// Fetch and display projects
async function loadProjects() {
    try {
        const response = await fetch(`${API_URL}/projects`);
        const projects = await response.json();
        
        if (projects.length === 0) {
            projectsContainer.innerHTML = '<p class="text-muted">No projects found. Be the first to post one!</p>';
            return;
        }

        projectsContainer.innerHTML = '';
        projects.forEach(project => {
            const card = document.createElement('div');
            card.className = 'card';
            
            let linksHtml = '';
            if (project.githubLink || project.linkedinLink) {
                linksHtml = '<div style="margin-top: 1rem; display: flex; gap: 0.5rem;">';
                if (project.githubLink) {
                    linksHtml += `<a href="${project.githubLink}" target="_blank" class="skill-tag" style="text-decoration:none; color:white; background: #333;">GitHub</a>`;
                }
                if (project.linkedinLink) {
                    linksHtml += `<a href="${project.linkedinLink}" target="_blank" class="skill-tag" style="text-decoration:none; color:white; background: #0077b5;">LinkedIn</a>`;
                }
                linksHtml += '</div>';
            }

            let msgPosterBtn = '';
            let applyBtn = '';
            // Only show message and apply button if logged in and not the creator
            if (currentUser && project.creator && project.creator.id !== currentUser.id) {
                msgPosterBtn = `<button class="btn btn-contact btn-msg-poster" style="margin-top:0.5rem" data-userid="${project.creator.id}">Message ${project.creator.name.split(' ')[0]}</button>`;
                applyBtn = `<button class="btn btn-contact btn-apply-proj" style="margin-top:0.5rem; background:#10b981;" data-id="${project.id}">Apply to Join</button>`;
            }

            const workspaceBtn = `<a href="workspace.html?id=${project.id}" class="btn primary-btn" style="margin-top:0.5rem; text-decoration:none; padding: 0.3rem 0.6rem; font-size: 0.8rem;">Open Workspace</a>`;

            card.innerHTML = `
                <div style="font-size: 0.8rem; color: var(--primary); margin-bottom: 0.2rem;">Posted by ${project.creator ? project.creator.name : 'Unknown'}</div>
                <div class="card-title">${project.title}</div>
                <div class="card-desc">${project.description}</div>
                <div class="skill-tags">
                    ${project.requiredSkills.map(skill => `<span class="skill-tag">${skill}</span>`).join('')}
                </div>
                ${linksHtml}
                <div style="display:flex; gap:0.5rem; flex-wrap:wrap;">
                    ${workspaceBtn}
                    ${msgPosterBtn}
                    ${applyBtn}
                </div>
            `;
            
            // Handle apply click
            const applyButton = card.querySelector('.btn-apply-proj');
            if (applyButton) {
                applyButton.addEventListener('click', async (e) => {
                    e.stopPropagation();
                    const msg = prompt("Write a brief message to the project owner:");
                    if (msg !== null) {
                        try {
                            const res = await fetch(`/api/projects/${project.id}/apply`, {
                                method: 'POST',
                                headers: {'Content-Type': 'application/json'},
                                body: JSON.stringify({ userId: currentUser.id, message: msg })
                            });
                            if(res.ok) alert("Application sent! The project owner will review your request.");
                            else alert("Failed to apply. You may have already applied.");
                        } catch(err) { alert("Error applying."); }
                    }
                });
            }

            // Handle message poster click
            const msgBtn = card.querySelector('.btn-msg-poster');
            if (msgBtn) {
                msgBtn.addEventListener('click', (e) => {
                    e.stopPropagation(); // prevent selecting the project card
                    modalInbox.classList.add('active');
                    currentChatUserId = parseInt(msgBtn.getAttribute('data-userid'));
                    loadConversations();
                });
            }

            // Add click listener to fetch matches
            card.addEventListener('click', () => {
                document.querySelectorAll('#projects-container .card').forEach(c => c.classList.remove('selected'));
                card.classList.add('selected');
                loadMatches(project.id);
            });
            
            projectsContainer.appendChild(card);
        });
    } catch (error) {
        console.error('Error loading projects:', error);
        projectsContainer.innerHTML = '<p class="text-muted" style="color: #ef4444;">Failed to load projects.</p>';
    }
}

// Fetch and display matches for a project
async function loadMatches(projectId) {
    matchesContainer.innerHTML = '<p class="loading">Finding the best developers...</p>';
    
    try {
        const response = await fetch(`${API_URL}/projects/${projectId}/matches`);
        const matches = await response.json();
        
        if (matches.length === 0) {
            matchesContainer.innerHTML = '<p class="text-muted">No matching developers found for these skills.</p>';
            return;
        }

        matchesContainer.innerHTML = '';
        matches.forEach(match => {
            const card = document.createElement('div');
            card.className = 'card';
            card.innerHTML = `
                <span class="match-score">${match.matchScore}% Match</span>
                <div class="card-title">${match.user.name}</div>
                <div class="card-desc">${match.user.title || ''}<br>${match.user.bio || ''}</div>
                <div class="skill-tags">
                    ${match.user.skills.map(skill => `<span class="skill-tag">${skill}</span>`).join('')}
                </div>
                <button class="btn btn-contact" data-userid="${match.user.id}">Message ${match.user.name.split(' ')[0]}</button>
            `;
            matchesContainer.appendChild(card);
        });

        // Add contact event listeners
        document.querySelectorAll('.btn-contact').forEach(btn => {
            btn.addEventListener('click', (e) => {
                e.stopPropagation(); // prevent card selection
                const targetUserId = parseInt(btn.getAttribute('data-userid'));
                if (currentUser.id === targetUserId) return alert("You can't message yourself.");
                
                modalInbox.classList.add('active');
                currentChatUserId = targetUserId;
                loadConversations(); // which will also open the chat
            });
        });
    } catch (error) {
        console.error('Error loading matches:', error);
        matchesContainer.innerHTML = '<p class="text-muted" style="color: #ef4444;">Failed to load matches.</p>';
    }
}

// Handle Forms
formProject.addEventListener('submit', async (e) => {
    e.preventDefault();
    const project = {
        title: document.getElementById('project-title').value,
        description: document.getElementById('project-desc').value,
        requiredSkills: document.getElementById('project-skills').value.split(',').map(s => s.trim()),
        creatorId: currentUser.id,
        githubLink: document.getElementById('project-github').value || null,
        linkedinLink: document.getElementById('project-linkedin').value || null
    };

    try {
        const res = await fetch(`${API_URL}/projects`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(project)
        });
        if (res.ok) {
            modalProject.classList.remove('active');
            formProject.reset();
            loadProjects();
            alert('Project posted successfully!');
        }
    } catch (error) {
        console.error('Error posting project:', error);
        alert('Failed to post project.');
    }
});

// Messaging Logic
async function checkUnreadMessages() {
    if (!currentUser) return;
    try {
        const res = await fetch(`${API_URL}/users/${currentUser.id}/messages`);
        const messages = await res.json();
        // A simple badge showing total messages received
        const receivedCount = messages.filter(m => m.receiverId === currentUser.id).length;
        if (receivedCount > 0) {
            inboxBadge.textContent = receivedCount;
            inboxBadge.style.display = 'inline-block';
        }
        
        // If chat is open, refresh it
        if (modalInbox.classList.contains('active') && currentChatUserId) {
            loadChat(currentChatUserId, messages);
        }
    } catch(e) {}
}

async function loadConversations() {
    if (!currentUser) return;
    try {
        const res = await fetch(`${API_URL}/users/${currentUser.id}/messages`);
        const messages = await res.json();
        
        // Group by user
        const conversations = {};
        messages.forEach(m => {
            const otherId = m.senderId === currentUser.id ? m.receiverId : m.senderId;
            if (!conversations[otherId]) {
                conversations[otherId] = { id: otherId, latestTime: m.timestamp, messages: [] };
            }
            conversations[otherId].messages.push(m);
            if (m.timestamp > conversations[otherId].latestTime) conversations[otherId].latestTime = m.timestamp;
        });

        // Add currentChatUserId if it doesn't exist yet in history (starting new chat)
        if (currentChatUserId && !conversations[currentChatUserId]) {
            conversations[currentChatUserId] = { id: currentChatUserId, latestTime: new Date().toISOString(), messages: [] };
        }

        const sortedIds = Object.keys(conversations).sort((a,b) => new Date(conversations[b].latestTime) - new Date(conversations[a].latestTime));
        
        conversationsList.innerHTML = '';
        if (sortedIds.length === 0) {
            conversationsList.innerHTML = '<p class="text-muted" style="padding: 1rem;">No conversations yet.</p>';
        }

        sortedIds.forEach(id => {
            const userId = parseInt(id);
            const otherUser = allUsers.find(u => u.id === userId) || {name: 'Unknown'};
            const div = document.createElement('div');
            div.className = `conversation-item ${userId === currentChatUserId ? 'active' : ''}`;
            div.innerHTML = `<strong>${otherUser.name}</strong>`;
            div.addEventListener('click', () => {
                currentChatUserId = userId;
                document.querySelectorAll('.conversation-item').forEach(c => c.classList.remove('active'));
                div.classList.add('active');
                loadChat(userId, conversations[userId].messages);
            });
            conversationsList.appendChild(div);
        });

        if (currentChatUserId && conversations[currentChatUserId]) {
            loadChat(currentChatUserId, conversations[currentChatUserId].messages);
        } else {
            chatArea.style.display = 'none';
            chatEmpty.style.display = 'flex';
        }

    } catch (e) {
        console.error('Error loading conversations', e);
    }
}

function loadChat(userId, messages) {
    chatEmpty.style.display = 'none';
    chatArea.style.display = 'flex';
    const otherUser = allUsers.find(u => u.id === userId) || {name: 'Unknown'};
    chatWithName.textContent = `Chat with ${otherUser.name}`;
    
    chatMessages.innerHTML = '';
    messages.forEach(m => {
        const isSentByMe = m.senderId === currentUser.id;
        const time = new Date(m.timestamp).toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'});
        chatMessages.innerHTML += `
            <div class="message-bubble ${isSentByMe ? 'message-sent' : 'message-received'}">
                <div>${m.content}</div>
                <div class="message-time">${time}</div>
            </div>
        `;
    });
    chatMessages.scrollTop = chatMessages.scrollHeight;
}

btnSendMessage.addEventListener('click', async () => {
    const text = chatInput.value.trim();
    if (!text || !currentUser || !currentChatUserId) return;
    
    try {
        await fetch(`${API_URL}/messages`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                senderId: currentUser.id,
                receiverId: currentChatUserId,
                content: text
            })
        });
        chatInput.value = '';
        checkUnreadMessages(); // refresh view
        loadConversations();
    } catch(e) {
        console.error('Failed to send message', e);
    }
});

chatInput.addEventListener('keypress', (e) => {
    if (e.key === 'Enter') btnSendMessage.click();
});

// Init
loadUsers().then(() => loadProjects());
